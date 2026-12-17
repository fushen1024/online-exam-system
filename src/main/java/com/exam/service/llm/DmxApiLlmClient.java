package com.exam.service.llm;

import com.exam.common.JacksonObjectMapperFactory;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * DMXAPI 客户端（docs/07 0、2.2）。
 * <p>
 * 端点 {@code POST {base_url}/chat/completions}，协议完全兼容 OpenAI Chat Completions；
 * 使用 JDK 11+ 内置 {@link HttpClient}，<b>不引入 OpenAI SDK</b>。
 * <p>
 * 鉴权：{@code Authorization: sk-xxx}（直接放 Key）；首次返回 401 时自动改用
 * {@code Authorization: Bearer sk-xxx} 重试一次，仍失败抛 {@link LlmAuthException}。
 * <p>
 * 日志脱敏：不打印 API Key，不打印完整 Prompt / 学生作答。
 */
@Component
@Profile("!mock-llm")
public class DmxApiLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(DmxApiLlmClient.class);

    private static final ObjectMapper MAPPER = JacksonObjectMapperFactory.shared();

    /** 连接超时（秒） */
    private static final int CONNECT_TIMEOUT_SECONDS = 10;
    /** 错误信息预览长度 */
    private static final int ERROR_PREVIEW_MAX = 300;

    private final LlmConfigService llmConfigService;
    private final HttpClient httpClient;

    @Autowired
    public DmxApiLlmClient(LlmConfigService llmConfigService) {
        this.llmConfigService = llmConfigService;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(CONNECT_TIMEOUT_SECONDS))
                .version(HttpClient.Version.HTTP_1_1)
                .build();
    }

    @Override
    public LlmResponse chat(LlmRequest request) throws LlmException {
        if (request == null) {
            throw new LlmException(LlmException.Type.BAD_REQUEST, "请求不能为空");
        }
        // 未保存 Key 时直接抛 400，不发起任何外部请求
        // （是否启用由 LlmGradeService 在批改入口统一校验，测试连接不受 enabled 影响）
        LlmRuntimeConfig config = llmConfigService.requireForTest();

        String url = config.getBaseUrl() + "/chat/completions";
        String body = buildBody(request);
        int timeoutSeconds = request.getTimeoutSeconds() > 0
                ? request.getTimeoutSeconds() : config.getTimeoutSeconds();

        long start = System.currentTimeMillis();
        HttpResponse<String> response = send(url, body, config.getApiKey(), timeoutSeconds);

        if (response.statusCode() == 401) {
            // 鉴权兼容：部分中转站要求 Bearer 前缀
            log.warn("大模型鉴权失败（401），改用 Bearer 前缀重试一次 model={}", request.getModel());
            response = send(url, body, "Bearer " + config.getApiKey(), timeoutSeconds);
            if (response.statusCode() == 401) {
                throw new LlmAuthException("API Key 鉴权失败（401），请检查 Key 是否正确");
            }
        }

        int status = response.statusCode();
        String respBody = response.body() == null ? "" : response.body();
        long costMs = System.currentTimeMillis() - start;

        if (status < 200 || status >= 300) {
            throw classify(status, respBody, request.getModel());
        }

        JsonNode root;
        try {
            root = MAPPER.readTree(respBody);
        } catch (Exception e) {
            throw new LlmParseException("响应不是合法 JSON（HTTP " + status + "）", e);
        }

        // 部分中转站在 HTTP 200 中返回 error 节点
        if (root.has("error") && root.path("choices").isMissingNode()) {
            throw classify(status, respBody, request.getModel());
        }

        JsonNode choices = root.path("choices");
        if (!choices.isArray() || choices.isEmpty()) {
            throw new LlmParseException("响应缺少 choices 字段");
        }
        String content = choices.get(0).path("message").path("content").asText(null);
        if (content == null || content.isBlank()) {
            throw new LlmParseException("模型返回内容为空");
        }

        LlmResponse result = new LlmResponse();
        result.setContent(content);
        result.setActualModel(root.path("model").asText(request.getModel()));
        JsonNode usage = root.path("usage");
        result.setPromptTokens(usage.path("prompt_tokens").asInt(0));
        result.setCompletionTokens(usage.path("completion_tokens").asInt(0));
        result.setTotalTokens(usage.path("total_tokens").asInt(0));
        result.setCostMs(costMs);

        log.info("大模型调用成功 model={} actualModel={} costMs={} tokens={}/{}/{}",
                request.getModel(), result.getActualModel(), costMs,
                result.getPromptTokens(), result.getCompletionTokens(), result.getTotalTokens());
        return result;
    }

    // ================= 内部实现 =================

    private String buildBody(LlmRequest request) throws LlmException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", request.getModel());
        List<Map<String, String>> messages = new ArrayList<>();
        if (request.getMessages() != null) {
            for (LlmMessage message : request.getMessages()) {
                Map<String, String> item = new LinkedHashMap<>();
                item.put("role", message.getRole());
                item.put("content", message.getContent());
                messages.add(item);
            }
        }
        body.put("messages", messages);
        body.put("temperature", request.getTemperature());
        body.put("max_tokens", request.getMaxTokens());
        body.put("stream", false);
        try {
            return MAPPER.writeValueAsString(body);
        } catch (Exception e) {
            throw new LlmException(LlmException.Type.BAD_REQUEST, "请求体序列化失败", e);
        }
    }

    private HttpResponse<String> send(String url, String body, String authorization, int timeoutSeconds)
            throws LlmException {
        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(Math.max(5, timeoutSeconds)))
                .header("Content-Type", "application/json")
                .header("Authorization", authorization)
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
        try {
            return httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (HttpTimeoutException e) {
            throw new LlmTimeoutException("接口超时（" + timeoutSeconds + "s）", e);
        } catch (IOException e) {
            throw new LlmNetworkException("网络不可达：" + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LlmNetworkException("请求被中断", e);
        }
    }

    /** 按 HTTP 状态码与返回体分类异常（docs/07 第 9 章） */
    private LlmException classify(int status, String respBody, String model) {
        String message = extractErrorMessage(respBody);
        String lower = (message + " " + respBody).toLowerCase();

        if (isInsufficientBalance(lower)) {
            return new LlmInsufficientBalanceException("大模型账户余额不足，请充值");
        }
        if (status == 400) {
            return new LlmBadRequestException("模型名 " + model + " 无效或请求参数错误：" + message);
        }
        if (status == 429) {
            return new LlmRateLimitException("接口限流（429）：" + message);
        }
        if (status >= 500) {
            return new LlmServerException("大模型服务异常（HTTP " + status + "）：" + message);
        }
        return new LlmException(LlmException.Type.UNKNOWN,
                "大模型调用失败（HTTP " + status + "）：" + message);
    }

    private boolean isInsufficientBalance(String lower) {
        return lower.contains("insufficient")
                || lower.contains("balance")
                || lower.contains("quota")
                || lower.contains("credit")
                || lower.contains("余额")
                || lower.contains("额度")
                || lower.contains("欠费");
    }

    /** 提取错误信息：优先 {@code error.message}，否则截断原文 */
    private String extractErrorMessage(String respBody) {
        if (respBody == null || respBody.isBlank()) {
            return "无返回内容";
        }
        try {
            JsonNode root = MAPPER.readTree(respBody);
            JsonNode error = root.path("error");
            if (error.isObject() && error.hasNonNull("message")) {
                return truncate(error.get("message").asText());
            }
            if (root.hasNonNull("message")) {
                return truncate(root.get("message").asText());
            }
        } catch (Exception ignored) {
            // 非 JSON，走原文截断
        }
        return truncate(respBody.replaceAll("\\s+", " "));
    }

    private String truncate(String text) {
        if (text == null) {
            return "";
        }
        return text.length() > ERROR_PREVIEW_MAX ? text.substring(0, ERROR_PREVIEW_MAX) + "…" : text;
    }
}

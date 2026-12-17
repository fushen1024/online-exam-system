package com.exam.service.llm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 模拟客户端（docs/07 11.1）：无网络 / 无 Key 时的开发与离线演示。
 * <p>
 * 通过 Spring Profile 切换：激活 {@code mock-llm} 时本实现生效，
 * 此时 {@link DmxApiLlmClient}（{@code @Profile("!mock-llm")}）不注册。
 * <p>
 * 返回固定格式 JSON；分数按题目满分的 70% 给出，避免演示时越界。
 */
@Component
@Profile("mock-llm")
public class MockLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(MockLlmClient.class);

    private static final Pattern FULL_SCORE_PATTERN = Pattern.compile("【满分】\\s*([0-9.]+)");

    @Override
    public LlmResponse chat(LlmRequest request) {
        BigDecimal fullScore = extractFullScore(request);
        BigDecimal score = fullScore.multiply(new BigDecimal("0.7"))
                .setScale(1, RoundingMode.HALF_UP);

        LlmResponse response = new LlmResponse();
        response.setContent("{\"score\": " + score.toPlainString()
                + ", \"comment\": \"【模拟批改】要点基本完整，表述可更精确。\"}");
        response.setActualModel("mock");
        response.setPromptTokens(0);
        response.setCompletionTokens(0);
        response.setTotalTokens(0);
        response.setCostMs(0L);

        log.info("模拟批改返回 model={} score={}/{}", request.getModel(), score, fullScore);
        return response;
    }

    private BigDecimal extractFullScore(LlmRequest request) {
        if (request == null || request.getMessages() == null) {
            return BigDecimal.TEN;
        }
        for (LlmMessage message : request.getMessages()) {
            String content = message.getContent();
            if (content == null) {
                continue;
            }
            Matcher matcher = FULL_SCORE_PATTERN.matcher(content);
            if (matcher.find()) {
                try {
                    return new BigDecimal(matcher.group(1));
                } catch (NumberFormatException ignored) {
                    // 落到默认值
                }
            }
        }
        return BigDecimal.TEN;
    }
}

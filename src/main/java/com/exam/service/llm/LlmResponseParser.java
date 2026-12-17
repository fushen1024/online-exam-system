package com.exam.service.llm;

import com.exam.common.JacksonObjectMapperFactory;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 模型返回解析（docs/07 5.2 容错策略）。
 * <p>
 * 按优先级依次尝试：
 * <ol>
 *   <li>直接解析 JSON</li>
 *   <li>剥离 {@code ```json ... ```} 代码块标记后重试</li>
 *   <li>正则提取第一个 {@code {...}} 片段后重试</li>
 *   <li>正则提取 {@code score} 数字，评语留空</li>
 *   <li>全部失败 → 抛 {@link LlmParseException}（由上层重试）</li>
 * </ol>
 */
public final class LlmResponseParser {

    private static final ObjectMapper MAPPER = JacksonObjectMapperFactory.shared();

    /** 提取 score 数字的兜底正则 */
    private static final Pattern SCORE_PATTERN = Pattern.compile("\"score\"\\s*:\\s*([0-9.]+)");
    /** 代码块标记 */
    private static final Pattern CODE_FENCE = Pattern.compile("(?s)```(?:json)?\\s*(.*?)\\s*```");
    /** 错误提示中附带的原文预览长度 */
    private static final int PREVIEW_MAX = 200;

    private LlmResponseParser() {
    }

    /**
     * @param content 模型返回的文本内容
     * @return 解析出的分数与评语
     * @throws LlmParseException 四种策略全部失败
     */
    public static LlmParsedResult parse(String content) throws LlmParseException {
        if (content == null || content.isBlank()) {
            throw new LlmParseException("模型返回内容为空");
        }
        String text = content.trim();

        // 1. 直接解析
        LlmParsedResult result = tryJson(text);
        if (result != null) {
            return result;
        }

        // 2. 剥离代码块标记
        String stripped = stripCodeFence(text);
        if (!stripped.equals(text)) {
            result = tryJson(stripped);
            if (result != null) {
                return result;
            }
        }

        // 3. 提取第一个 {...} 片段
        String fragment = extractFirstJsonObject(stripped);
        if (fragment != null) {
            result = tryJson(fragment);
            if (result != null) {
                return result;
            }
        }

        // 4. 仅提取 score 数字，评语留空
        Matcher matcher = SCORE_PATTERN.matcher(text);
        if (matcher.find()) {
            try {
                return LlmParsedResult.of(new BigDecimal(matcher.group(1)), null);
            } catch (NumberFormatException ignored) {
                // 落入第 5 步
            }
        }

        // 5. 全部失败
        throw new LlmParseException("返回格式解析失败：" + preview(text));
    }

    /** 尝试按 JSON 解析，要求存在可转成数字的 score 字段 */
    private static LlmParsedResult tryJson(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            JsonNode root = MAPPER.readTree(text);
            if (root == null || !root.isObject()) {
                return null;
            }
            JsonNode scoreNode = root.get("score");
            if (scoreNode == null || scoreNode.isNull()) {
                return null;
            }
            BigDecimal score = new BigDecimal(scoreNode.asText().trim());
            JsonNode commentNode = root.get("comment");
            String comment = (commentNode == null || commentNode.isNull())
                    ? null : commentNode.asText();
            return LlmParsedResult.of(score, comment);
        } catch (Exception e) {
            return null;
        }
    }

    private static String stripCodeFence(String text) {
        Matcher matcher = CODE_FENCE.matcher(text);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return text;
    }

    /** 提取第一个配对完整的 {...} 片段（跳过字符串字面量内的括号） */
    private static String extractFirstJsonObject(String text) {
        int start = text.indexOf('{');
        if (start < 0) {
            return null;
        }
        int depth = 0;
        boolean inString = false;
        boolean escaped = false;
        for (int i = start; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (c == '"') {
                inString = true;
            } else if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return text.substring(start, i + 1);
                }
            }
        }
        return null;
    }

    private static String preview(String text) {
        String flat = text.replaceAll("\\s+", " ");
        return flat.length() > PREVIEW_MAX ? flat.substring(0, PREVIEW_MAX) + "…" : flat;
    }
}

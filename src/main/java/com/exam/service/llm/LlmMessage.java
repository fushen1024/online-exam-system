package com.exam.service.llm;

import lombok.Data;

/**
 * 大模型对话消息（OpenAI 兼容格式）。
 */
@Data
public class LlmMessage {

    /** system / user / assistant */
    private String role;
    private String content;

    public LlmMessage() {
    }

    public LlmMessage(String role, String content) {
        this.role = role;
        this.content = content;
    }

    public static LlmMessage system(String content) {
        return new LlmMessage("system", content);
    }

    public static LlmMessage user(String content) {
        return new LlmMessage("user", content);
    }
}

package com.exam.service.llm;

import lombok.Data;

/**
 * 大模型响应（docs/07 2.1）。
 */
@Data
public class LlmResponse {

    /** choices[0].message.content */
    private String content;
    /** 响应中的 model（版本化快照名，如 gpt-4o-mini-2024-07-18） */
    private String actualModel;
    private int promptTokens;
    private int completionTokens;
    private int totalTokens;
    /** 本次调用耗时（毫秒） */
    private long costMs;
}

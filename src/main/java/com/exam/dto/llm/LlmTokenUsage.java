package com.exam.dto.llm;

import lombok.Data;

/**
 * 批量批改的 token 消耗汇总。
 */
@Data
public class LlmTokenUsage {

    private int prompt;
    private int completion;
    private int total;

    public void add(int promptTokens, int completionTokens, int totalTokens) {
        this.prompt += promptTokens;
        this.completion += completionTokens;
        this.total += totalTokens;
    }
}

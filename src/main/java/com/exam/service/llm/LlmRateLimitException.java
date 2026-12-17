package com.exam.service.llm;

/**
 * 429 限流：重试 2 次，退避 5s → 10s。
 */
public class LlmRateLimitException extends LlmException {

    private static final long serialVersionUID = 1L;

    public LlmRateLimitException(String message) {
        super(Type.RATE_LIMIT, message);
    }
}

package com.exam.service.llm;

/**
 * 读取超时：重试 2 次，退避 2s → 4s。
 */
public class LlmTimeoutException extends LlmException {

    private static final long serialVersionUID = 1L;

    public LlmTimeoutException(String message) {
        super(Type.TIMEOUT, message);
    }

    public LlmTimeoutException(String message, Throwable cause) {
        super(Type.TIMEOUT, message, cause);
    }
}

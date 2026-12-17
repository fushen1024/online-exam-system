package com.exam.service.llm;

/**
 * 网络不可达：重试 2 次，退避 2s → 4s。
 */
public class LlmNetworkException extends LlmException {

    private static final long serialVersionUID = 1L;

    public LlmNetworkException(String message) {
        super(Type.NETWORK, message);
    }

    public LlmNetworkException(String message, Throwable cause) {
        super(Type.NETWORK, message, cause);
    }
}

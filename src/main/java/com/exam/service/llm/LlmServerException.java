package com.exam.service.llm;

/**
 * 5xx 服务端错误：重试 2 次，退避 2s → 4s。
 */
public class LlmServerException extends LlmException {

    private static final long serialVersionUID = 1L;

    public LlmServerException(String message) {
        super(Type.SERVER, message);
    }
}

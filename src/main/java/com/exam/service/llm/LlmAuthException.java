package com.exam.service.llm;

/**
 * 401 鉴权失败：API Key 无效或已过期。<b>不重试</b>（Bearer 前缀兼容重试已在客户端内完成）。
 */
public class LlmAuthException extends LlmException {

    private static final long serialVersionUID = 1L;

    public LlmAuthException(String message) {
        super(Type.AUTH, message);
    }
}

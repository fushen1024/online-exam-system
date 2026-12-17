package com.exam.service.llm;

/**
 * 返回内容解析失败（docs/07 5.2 步骤 5）：重试 1 次。
 */
public class LlmParseException extends LlmException {

    private static final long serialVersionUID = 1L;

    public LlmParseException(String message) {
        super(Type.PARSE, message);
    }

    public LlmParseException(String message, Throwable cause) {
        super(Type.PARSE, message, cause);
    }
}

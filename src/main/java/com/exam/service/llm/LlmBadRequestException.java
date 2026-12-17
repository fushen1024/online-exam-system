package com.exam.service.llm;

/**
 * 400 请求错误：模型名无效等。<b>不重试</b>，提示核对 DMXAPI 模型价格页。
 */
public class LlmBadRequestException extends LlmException {

    private static final long serialVersionUID = 1L;

    public LlmBadRequestException(String message) {
        super(Type.BAD_REQUEST, message);
    }
}

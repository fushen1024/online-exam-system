package com.exam.service.llm;

/**
 * 大模型账户余额不足：<b>立即失败，不重试</b>，提示充值。
 */
public class LlmInsufficientBalanceException extends LlmException {

    private static final long serialVersionUID = 1L;

    public LlmInsufficientBalanceException(String message) {
        super(Type.INSUFFICIENT_BALANCE, message);
    }
}

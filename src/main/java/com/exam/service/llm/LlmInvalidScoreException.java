package com.exam.service.llm;

/**
 * 模型返回分数越界（不在 [0, 满分] 内，docs/07 5.3）：不采用，按失败处理并重试 1 次。
 */
public class LlmInvalidScoreException extends LlmException {

    private static final long serialVersionUID = 1L;

    public LlmInvalidScoreException(String message) {
        super(Type.INVALID_SCORE, message);
    }
}

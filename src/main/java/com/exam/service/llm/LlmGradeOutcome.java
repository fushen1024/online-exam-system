package com.exam.service.llm;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 单题批改结果（批改器内部返回）。
 */
@Data
public class LlmGradeOutcome {

    private Long paperQuestionId;
    private Long paperId;
    private boolean success;
    /** 失败原因（成功时为空） */
    private String reason;

    private BigDecimal aiScore;
    private String aiComment;
    /** 请求模型名 */
    private String model;
    /** 响应中的实际模型名 */
    private String actualModel;
    private long costMs;
    private int promptTokens;
    private int completionTokens;
    private int totalTokens;
    /** 空作答直接判 0 分（未调用模型） */
    private boolean emptyAnswer;

    public static LlmGradeOutcome fail(Long paperQuestionId, Long paperId, String reason) {
        LlmGradeOutcome o = new LlmGradeOutcome();
        o.setPaperQuestionId(paperQuestionId);
        o.setPaperId(paperId);
        o.setSuccess(false);
        o.setReason(reason);
        return o;
    }
}

package com.exam.dto.llm;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 单题重新批改结果（POST /teacher/grade/llm-one）。
 */
@Data
public class LlmOneResult {

    private Long paperQuestionId;
    private BigDecimal aiScore;
    private String aiComment;
    /** 请求模型名 */
    private String model;
    /** 响应中的实际模型名 */
    private String actualModel;
    private long costMs;
    private int totalTokens;
    /** 是否因空作答直接判 0 分（未调用模型） */
    private boolean emptyAnswer;
}

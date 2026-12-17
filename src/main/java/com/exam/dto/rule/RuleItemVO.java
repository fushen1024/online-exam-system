package com.exam.dto.rule;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 规则明细响应项。
 */
@Data
public class RuleItemVO {

    private Long id;
    private Long ruleId;
    private Long typeId;
    private String typeName;
    /** SINGLE / MULTI / JUDGE / TEXT */
    private String answerForm;
    private Integer questionCount;
    private BigDecimal scorePerQuestion;
    private Integer difficultyMin;
    private Integer difficultyMax;
    private String knowledgeFilter;
    private Integer sortOrder;
    /** 当前题库可用题量（按本明细过滤条件精确统计） */
    private Integer available;
}

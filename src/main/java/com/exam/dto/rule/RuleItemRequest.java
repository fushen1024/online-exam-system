package com.exam.dto.rule;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 组卷规则明细请求项（F-51）。
 */
@Data
public class RuleItemRequest {

    /** 题型 ID（必填） */
    private Long typeId;

    /** 抽取数量，> 0 */
    private Integer questionCount;

    /** 每题分值，> 0 */
    private BigDecimal scorePerQuestion;

    /** 难度下限，可空 */
    private Integer difficultyMin;

    /** 难度上限，可空 */
    private Integer difficultyMax;

    /** 知识点过滤（逗号分隔），可空 */
    private String knowledgeFilter;
}

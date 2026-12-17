package com.exam.entity;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 组卷规则明细。表 paper_rule_item。
 */
@Data
public class PaperRuleItem {

    private Long id;
    private Long ruleId;
    private Long typeId;
    /** 抽取数量，> 0 */
    private Integer questionCount;
    /** 每题分值，> 0 */
    private BigDecimal scorePerQuestion;
    private Integer difficultyMin;
    private Integer difficultyMax;
    /** 知识点过滤（逗号分隔），可空 */
    private String knowledgeFilter;
    private Integer sortOrder;

    // ---- 关联字段（查询时填充，非表字段） ----
    private String typeName;
    private String answerForm;
    /** 当前题库可用题量（按本明细的过滤条件精确统计） */
    private Integer available;
}

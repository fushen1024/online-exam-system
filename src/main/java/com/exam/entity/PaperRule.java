package com.exam.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 组卷规则主表。表 paper_rule。
 */
@Data
public class PaperRule {

    private Long id;
    private Long teacherId;
    private String name;
    private BigDecimal totalScore;
    /** 建议时长（分钟） */
    private Integer suggestDuration;
    private String description;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ---- 关联字段（查询时填充，非表字段） ----
    private List<PaperRuleItem> items;
    /** 引用该规则的考试数量 */
    private Integer examCount;
}

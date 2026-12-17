package com.exam.dto.grade;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 各题正确率（成绩统计）。
 */
@Data
public class QuestionAccuracyVO {

    private Integer sortOrder;
    private String typeName;
    private String stem;
    private BigDecimal score;
    private Integer totalCount;
    private Integer correctCount;
    /** 正确率（0–100，保留一位小数） */
    private BigDecimal accuracy;
}

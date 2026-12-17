package com.exam.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 题目。表 question。
 */
@Data
public class Question {

    private Long id;
    private Long typeId;
    private Long teacherId;
    private String stem;
    /** 题干规范化后 MD5，用于查重 */
    private String stemHash;
    /** 客观题答案：单选 "A"；多选 "A,C"；判断 "T"/"F"；主观题为空 */
    private String answer;
    /** 主观题参考答案 */
    private String referenceAnswer;
    /** 主观题评分标准 */
    private String rubric;
    private String analysis;
    /** 1-5 */
    private Integer difficulty;
    private String knowledge;
    private BigDecimal defaultScore;
    /** 软删除标志 */
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ---- 关联字段（查询时填充，非表字段） ----
    private String typeName;
    private String answerForm;
    private List<QuestionOption> options;

    public boolean isActive() {
        return enabled != null && enabled == 1;
    }
}

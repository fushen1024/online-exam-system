package com.exam.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 成绩。表 exam_grade。
 * <p>
 * 逐题分数在 {@link ExamPaperQuestion#getGotScore()}，模型建议分在 aiScore（永不覆盖），
 * 本表只存汇总，便于统计查询。
 */
@Data
public class ExamGrade {

    private Long id;
    private Long paperId;
    private Long examId;
    private Long studentId;
    private BigDecimal objectiveScore;
    private BigDecimal subjectiveScore;
    private BigDecimal totalScore;
    private BigDecimal fullScore;
    /** NONE / PENDING / DONE / PARTIAL_FAILED */
    private String llmStatus;
    private Integer teacherReviewed;
    private LocalDateTime reviewedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ---- 关联字段（查询时填充，非表字段） ----
    private String studentNo;
    private String realName;
    private String paperNo;
    private String examTitle;
    private Integer switchCount;
    private String submitType;
    private LocalDateTime submittedAt;
}

package com.exam.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 试卷题目快照。表 exam_paper_question。
 * <p>
 * 快照写入后，学生端查询永不 join question 表。
 * <b>安全要求</b>：学生端不得返回 answerSnapshot / referenceSnapshot / rubricSnapshot / analysisSnapshot。
 */
@Data
public class ExamPaperQuestion {

    private Long id;
    private Long paperId;
    /** 原题 ID，仅作追溯 */
    private Long questionId;
    private Integer sortOrder;
    private String typeName;
    /** SINGLE / MULTI / JUDGE / TEXT */
    private String answerForm;
    private String stemSnapshot;
    /** 选项快照 JSON：[{"label":"A","content":"..."}] */
    private String optionsSnapshot;
    private String answerSnapshot;
    private String referenceSnapshot;
    private String rubricSnapshot;
    private String analysisSnapshot;
    /** 本题分值（取规则分值） */
    private BigDecimal score;
    /** 客观题判分结果 */
    private Integer isCorrect;
    /** 最终得分，主观题未批改时为 NULL */
    private BigDecimal gotScore;
    /** 大模型建议分，永不覆盖 */
    private BigDecimal aiScore;
    /** 大模型评语，永不覆盖 */
    private String aiComment;
    private String teacherComment;
    private Integer teacherReviewed;
    private LocalDateTime gradedAt;

    // ---- 关联字段（查询时填充，非表字段） ----
    /** 学生作答（客观题） */
    private String answerChoice;
    /** 学生作答（主观题） */
    private String answerText;
    private LocalDateTime savedAt;
}

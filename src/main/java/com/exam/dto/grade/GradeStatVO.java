package com.exam.dto.grade;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 成绩统计（F-85）：平均分、最高/最低分、及格率、各题正确率、错题榜。
 */
@Data
public class GradeStatVO {

    private Long examId;
    private String examTitle;

    /** 已交卷份数 */
    private Integer paperCount;
    private BigDecimal fullScore;
    private BigDecimal avgScore;
    private BigDecimal maxScore;
    private BigDecimal minScore;
    private Integer passCount;
    /** 及格率（0–100，保留一位小数） */
    private BigDecimal passRate;
    /** 及格线（满分 60%） */
    private BigDecimal passLine;

    private List<QuestionAccuracyVO> questionAccuracy = new ArrayList<>();
    private List<WrongRankVO> wrongRank = new ArrayList<>();
}

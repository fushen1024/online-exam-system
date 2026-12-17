package com.exam.dto.grade;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 学生端「我的成绩」列表行（F-100）。
 */
@Data
public class StudentGradeVO {

    private Long examId;
    private String examTitle;
    private Long paperId;
    private String paperNo;

    private BigDecimal objectiveScore;
    private BigDecimal subjectiveScore;
    private BigDecimal totalScore;
    private BigDecimal fullScore;

    private LocalDateTime submittedAt;
    private String submitType;
}

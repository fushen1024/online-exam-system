package com.exam.dto.grade;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 某学生答卷详情（教师复核页 / 学生成绩详情页共用骨架）。
 */
@Data
public class PaperGradeDetailVO {

    private Long paperId;
    private Long examId;
    private Long studentId;
    private String studentNo;
    private String realName;
    private String paperNo;
    private String examTitle;
    private String paperStatus;
    private String submitType;
    private LocalDateTime submittedAt;
    private Integer switchCount;

    private BigDecimal objectiveScore;
    private BigDecimal subjectiveScore;
    private BigDecimal totalScore;
    private BigDecimal fullScore;
    private String llmStatus;
    private Integer teacherReviewed;

    /** 成绩是否已向学生发布 */
    private boolean published;

    private List<GradeQuestionVO> questions = new ArrayList<>();

    /** 未批改主观题数 */
    private Integer ungradedCount;
}

package com.exam.dto.studentexam;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 考试结果页数据（F-99 / B-13）。
 * <p>
 * 成绩明细仅在教师发布后可见，页面据此跳转到成绩详情。
 */
@Data
public class ExamResultVO {

    private Long paperId;
    private String paperNo;
    private Long examId;
    private String examTitle;
    private String className;
    private String status;
    private String statusLabel;
    private String submitType;
    private String submitTypeLabel;
    private LocalDateTime startedAt;
    private LocalDateTime deadlineAt;
    private LocalDateTime submittedAt;
    /** 切屏次数与上限 */
    private Integer switchCount;
    private Integer switchLimit;
    private Integer fullscreenExitCount;
    private Integer multiTabCount;
    private Integer answeredCount;
    private Integer totalCount;
    /** 定位结果：1 通过 / 0 未通过 / null 未校验 */
    private Integer locationPassed;
    private Integer locationBypass;
    private Double locationDistance;
    private Double locationAccuracy;
    /** 成绩是否已发布（未发布时页面不展示分数） */
    private boolean gradePublished;
    /** 客观题得分（仅成绩已发布时有值） */
    private BigDecimal objectiveScore;
}

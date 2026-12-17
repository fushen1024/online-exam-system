package com.exam.dto.studentexam;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 学生端「我的考试」列表项（F-93）。
 * <p>
 * 分栏（待参加 / 进行中 / 已结束）由 Service 按 {@code exam.status} 与本人试卷状态计算。
 */
@Data
public class StudentExamVO {

    private Long examId;
    private String title;
    private String description;
    private String className;
    private String ruleName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer durationMinutes;
    private String locationName;
    /** DRAFT / PUBLISHED / ONGOING / ENDED / GRADING / GRADED */
    private String status;
    private String statusLabel;
    private Integer maxSwitchCount;
    private Integer needRecord;
    private Integer needCamera;
    /** 允许半径（米） */
    private Integer radiusMeters;
    /** 规则总分 */
    private BigDecimal totalScore;
    /** 教师是否已设置定位（未设置则不做距离判定） */
    private boolean locationConfigured;

    // ---- 本人试卷 ----
    /** 本人试卷 ID，未生成时为 null */
    private Long paperId;
    private String paperNo;
    /** NOT_STARTED / IN_PROGRESS / SUBMITTED / FORCE_SUBMITTED，未生成时为 null */
    private String paperStatus;
    private String paperStatusLabel;
    private LocalDateTime startedAt;
    private LocalDateTime deadlineAt;
    private LocalDateTime submittedAt;
    private String submitType;
    private String submitTypeLabel;
    private Integer switchCount;
    /** 定位是否通过：1 通过 / 0 未通过 / null 未校验 */
    private Integer locationPassed;
    private Integer locationBypass;
    private Integer locationDistance;

    // ---- 分栏与操作 ----
    /** PENDING 待参加 / ONGOING 进行中 / FINISHED 已结束 */
    private String bucket;
    /** 是否可进入自检页（ONGOING 且未交卷） */
    private boolean canEnter;
    /** 是否续答（已有 IN_PROGRESS 试卷） */
    private boolean resumed;
    /** 是否已交卷（跳结果页） */
    private boolean submitted;
    /** 成绩是否已发布（可查看成绩） */
    private boolean gradePublished;
}

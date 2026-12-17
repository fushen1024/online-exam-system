package com.exam.dto.exam;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 考试响应（F-66）。
 * <p>
 * 状态与操作的对应关系严格遵循 docs/04 3.3，由服务端计算各操作是否可用。
 */
@Data
public class ExamVO {

    private Long id;
    private Long classId;
    private String className;
    private Long ruleId;
    private String ruleName;
    private String title;
    private String description;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer durationMinutes;
    private String locationName;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private Integer radiusMeters;
    private Integer maxSwitchCount;
    private Integer needRecord;
    private Integer needCamera;

    /** DRAFT / PUBLISHED / ONGOING / ENDED / GRADING / GRADED */
    private String status;
    /** 状态中文名 */
    private String statusLabel;
    private Integer gradePublished;
    private LocalDateTime gradePublishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ---- 关联统计 ----
    /** 规则总分 */
    private BigDecimal totalScore;
    /** 已提交试卷数 */
    private Integer submittedCount;
    /** 班级学生数 */
    private Integer studentCount;

    // ---- 操作可用性（docs/04 3.3） ----
    /** 是否可编辑参数（仅 DRAFT） */
    private boolean editable;
    /** 是否可发布（仅 DRAFT） */
    private boolean publishable;
    /** 是否可撤回（PUBLISHED 且 now < startTime） */
    private boolean withdrawable;
    /** 是否可提前结束（仅 ONGOING） */
    private boolean endable;
    /** 是否可批改 / 复核（ENDED / GRADING / GRADED） */
    private boolean gradable;
}

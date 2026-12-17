package com.exam.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 学生试卷实例（核心）。表 exam_paper。
 * <p>
 * {@code deadlineAt} 为服务端计时唯一依据，前端无法篡改；
 * {@code (examId, studentId)} 唯一约束保证每个学生每场考试只有一份试卷。
 */
@Data
public class ExamPaper {

    private Long id;
    private Long examId;
    private Long studentId;
    /** 试卷编号，如 E20261214001-S023 */
    private String paperNo;
    /** NOT_STARTED / IN_PROGRESS / SUBMITTED / FORCE_SUBMITTED */
    private String status;
    private LocalDateTime startedAt;
    /** 个人截止时间 */
    private LocalDateTime deadlineAt;
    private LocalDateTime submittedAt;
    /** MANUAL / TIMEOUT / SWITCH_LIMIT / TEACHER_FORCE */
    private String submitType;
    /** 切屏次数（服务端计数） */
    private Integer switchCount;
    private Integer fullscreenExitCount;
    private Integer multiTabCount;
    private Integer locationPassed;
    private BigDecimal locationLat;
    private BigDecimal locationLng;
    private BigDecimal locationAccuracy;
    private BigDecimal locationDistance;
    /** 教师是否手动放行 */
    private Integer locationBypass;
    private Integer recordEnabled;
    private Integer cameraEnabled;
    private LocalDateTime lastActiveAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ---- 关联字段（查询时填充，非表字段） ----
    private String studentNo;
    private String realName;
    private String examTitle;
    private LocalDateTime examEndAt;
    private Integer totalCount;
    private Integer answeredCount;
    private Integer abnormalCount;
    private Integer switchLimit;

    public boolean isSubmitted() {
        return "SUBMITTED".equals(status) || "FORCE_SUBMITTED".equals(status);
    }

    public boolean isInProgress() {
        return "IN_PROGRESS".equals(status);
    }

    public boolean isLocationBypassed() {
        return locationBypass != null && locationBypass == 1;
    }
}

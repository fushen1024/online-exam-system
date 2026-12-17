package com.exam.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 考试。表 exam。
 */
@Data
public class Exam {

    private Long id;
    private Long classId;
    /** 组织教师 */
    private Long teacherId;
    private Long ruleId;
    private String title;
    private String description;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    /** 作答时长（分钟） */
    private Integer durationMinutes;
    private String locationName;
    /** 组织教师定位纬度 */
    private BigDecimal latitude;
    /** 组织教师定位经度 */
    private BigDecimal longitude;
    private Integer radiusMeters;
    /** 切屏次数上限 */
    private Integer maxSwitchCount;
    private Integer needRecord;
    private Integer needCamera;
    /** DRAFT / PUBLISHED / ONGOING / ENDED / GRADING / GRADED */
    private String status;
    private Integer gradePublished;
    private LocalDateTime gradePublishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ---- 关联字段（查询时填充，非表字段） ----
    private String className;
    private String ruleName;
    private BigDecimal totalScore;
    /** 已提交试卷数 */
    private Integer submittedCount;
    /** 班级学生数 */
    private Integer studentCount;

    /**
     * 成绩是否已发布。
     * <p>
     * <b>注意</b>：方法名不能写成 {@code isGradePublished()}，否则会与 Lombok 生成的
     * {@code getGradePublished()}（Integer）构成同名 JavaBean 属性，导致 JSP EL 取到布尔值，
     * {@code ${exam.gradePublished == 1}} 抛 ELException。
     */
    public boolean gradePublishedFlag() {
        return gradePublished != null && gradePublished == 1;
    }

    public boolean isRecordRequired() {
        return needRecord != null && needRecord == 1;
    }

    public boolean isCameraRequired() {
        return needCamera != null && needCamera == 1;
    }
}

package com.exam.dto.studentexam;

import lombok.Data;

/**
 * 设备自检页所需的考试信息（F-94）。
 */
@Data
public class ExamCheckVO {

    private Long examId;
    private String title;
    private String description;
    private String className;
    private String status;
    private String statusLabel;
    private String startTime;
    private String endTime;
    private Integer durationMinutes;
    private String locationName;
    private Integer radiusMeters;
    /** 教师是否已配置定位（未配置则跳过距离判定） */
    private boolean locationConfigured;
    private Integer maxSwitchCount;
    private boolean needRecord;
    private boolean needCamera;

    // ---- 本人试卷 ----
    private Long paperId;
    private String paperStatus;
    private boolean alreadySubmitted;
    private boolean resumed;
    /** 定位是否已通过或教师已放行 */
    private boolean locationReady;
    private Integer locationPassed;
    private Integer locationBypass;
    private Double locationDistance;
    private Double locationAccuracy;
}

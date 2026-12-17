package com.exam.dto.proctor;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 监考看板学生行（docs/03 4.6、docs/05 11.1）。
 * <p>
 * {@code remainingSeconds} 由服务端计算，前端不做计时。
 */
@Data
public class MonitorStudentVO {

    private Long paperId;
    private Long studentId;
    private String studentNo;
    private String realName;
    /** NOT_STARTED / IN_PROGRESS / SUBMITTED / FORCE_SUBMITTED */
    private String status;
    private String statusLabel;
    private LocalDateTime startedAt;
    private LocalDateTime deadlineAt;
    private LocalDateTime submittedAt;
    private String submitType;
    private String submitTypeLabel;
    /** 服务端计算的剩余秒数 */
    private Long remainingSeconds;
    private Integer answeredCount;
    private Integer totalCount;
    private Integer switchCount;
    private Integer switchLimit;
    private Integer fullscreenExitCount;
    private Integer multiTabCount;
    /** 定位结果：true 通过 / false 未通过 / null 未校验 */
    private Boolean locationPassed;
    private Double locationDistance;
    private Double locationAccuracy;
    /** 教师是否已手动放行 */
    private boolean locationBypass;
    private boolean recordEnabled;
    private boolean cameraEnabled;
    /** 异常事件数（监考日志条数） */
    private Integer abnormalCount;
    private LocalDateTime lastActiveAt;

    // ---- 告警（docs/05 11.4） ----
    /** 切屏告警：NORMAL / WARN（= 上限-1）/ DANGER（≥ 上限） */
    private String switchAlert;
    /** 是否超过 2 分钟无活动 */
    private boolean idleAlert;
    /** 录屏或摄像头未启动（考试要求录屏/抓拍时） */
    private boolean deviceAlert;
    /** 行告警等级：NORMAL / WARN / DANGER，前端据此标黄标红 */
    private String alertLevel;
}

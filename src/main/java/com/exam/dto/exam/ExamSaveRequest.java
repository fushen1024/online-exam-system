package com.exam.dto.exam;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 保存考试（草稿）请求（F-60 ~ F-63）。
 * <p>
 * 时间参数格式 {@code yyyy-MM-dd HH:mm}。
 */
@Data
public class ExamSaveRequest {

    /** 编辑时必填；仅 DRAFT 状态可编辑 */
    private Long id;

    /** 班级 ID（必填，须属于本人） */
    private Long classId;

    /** 组卷规则 ID（必填，须属于本人） */
    private Long ruleId;

    /** 考试标题，1–150 位 */
    private String title;

    /** 考试说明，≤500 位 */
    private String description;

    /** 开始时间，yyyy-MM-dd HH:mm */
    private String startTime;

    /** 结束时间，yyyy-MM-dd HH:mm，须大于 startTime */
    private String endTime;

    /** 作答时长（分钟） */
    private Integer durationMinutes;

    /** 地点名称，如"教三 201" */
    private String locationName;

    /** 组织教师定位纬度 */
    private BigDecimal latitude;

    /** 组织教师定位经度 */
    private BigDecimal longitude;

    /** 允许半径（米），默认 30 */
    private Integer radiusMeters;

    /** 切屏次数上限，默认 3 */
    private Integer maxSwitchCount;

    /** 是否录屏，默认 1 */
    private Integer needRecord;

    /** 是否摄像头抓拍，默认 1 */
    private Integer needCamera;
}

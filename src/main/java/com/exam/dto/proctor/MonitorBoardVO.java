package com.exam.dto.proctor;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 监考看板数据（docs/03 4.6），每 10 秒轮询。
 */
@Data
public class MonitorBoardVO {

    private Long examId;
    private String examTitle;
    private String className;
    /** ONGOING / ENDED … */
    private String examStatus;
    private String examStatusLabel;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer durationMinutes;
    private Integer maxSwitchCount;
    private boolean needRecord;
    private boolean needCamera;
    /** 服务端当前时间（前端用于展示与校正） */
    private LocalDateTime serverNow;
    private MonitorSummaryVO summary = new MonitorSummaryVO();
    private List<MonitorStudentVO> students = new ArrayList<>();
}

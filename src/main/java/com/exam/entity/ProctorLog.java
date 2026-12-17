package com.exam.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 监考异常日志。表 proctor_log。只追加，不修改不删除。
 */
@Data
public class ProctorLog {

    private Long id;
    private Long examId;
    private Long paperId;
    private Long studentId;
    /** 见 com.exam.common.ProctorEvent */
    private String eventType;
    /** 附加信息（JSON 字符串） */
    private String detail;
    /** 前端上报的时间 */
    private LocalDateTime clientTime;
    /** 服务端接收时间（判定以此为准） */
    private LocalDateTime createdAt;

    // ---- 关联字段（查询时填充，非表字段） ----
    private String studentNo;
    private String realName;
}

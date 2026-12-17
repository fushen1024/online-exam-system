package com.exam.dto.proctor;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 监考日志时间线项（docs/05 12.3）。
 */
@Data
public class ProctorLogVO {

    private Long id;
    private String eventType;
    private String eventLabel;
    /** 是否为异常事件（前端高亮） */
    private boolean abnormal;
    private String detail;
    /** 前端上报时间 */
    private LocalDateTime clientTime;
    /** 服务端接收时间（判定以此为准） */
    private LocalDateTime createdAt;
    private String studentNo;
    private String realName;
}

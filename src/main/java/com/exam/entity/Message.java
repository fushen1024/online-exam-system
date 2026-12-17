package com.exam.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 消息。表 message。
 */
@Data
public class Message {

    private Long id;
    private Long senderId;
    /** EXAM / GRADE / CLASS / SYSTEM */
    private String msgType;
    private String title;
    private String content;
    /** 关联对象 ID（考试 ID / 班级 ID） */
    private Long refId;
    /** CLASS / USER */
    private String targetType;
    private Long targetId;
    private LocalDateTime createdAt;

    // ---- 关联字段（查询时填充，非表字段） ----
    private String senderName;
    /** 当前用户是否已读 */
    private Integer isRead;
    private LocalDateTime readAt;
}

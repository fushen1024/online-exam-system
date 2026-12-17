package com.exam.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 消息已读状态。表 message_read。
 */
@Data
public class MessageRead {

    private Long id;
    private Long messageId;
    private Long userId;
    private Integer isRead;
    private LocalDateTime readAt;
}

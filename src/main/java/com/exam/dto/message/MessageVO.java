package com.exam.dto.message;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学生端消息列表项。
 */
@Data
public class MessageVO {

    private Long id;
    private String msgType;
    /** 消息类型中文名 */
    private String msgTypeLabel;
    private String title;
    private String content;
    /** 关联对象 ID（考试 ID / 班级 ID / 成绩 ID） */
    private Long refId;
    private String senderName;
    /** 1 已读 / 0 未读 */
    private Integer isRead;
    private LocalDateTime readAt;
    private LocalDateTime createdAt;
}

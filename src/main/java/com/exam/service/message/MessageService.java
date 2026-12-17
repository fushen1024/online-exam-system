package com.exam.service.message;

import com.exam.common.PageResult;
import com.exam.dto.message.MessageVO;

/**
 * 消息服务。
 * <p>
 * <b>跨模块公共入口</b>：M3 考试发布、M5 成绩发布均通过
 * {@link #sendToClass} / {@link #sendToUser} 推送通知。
 */
public interface MessageService {

    /**
     * 向班级全体学生发送消息（发布时为每个学生插入一条 message_read，is_read=0）。
     *
     * @param senderId 发送人（教师 / 管理员）ID
     * @param classId  目标班级 ID
     * @param msgType  消息类型，取 {@link com.exam.common.MsgType} 常量
     * @param title    标题，1–150 位
     * @param content  正文，1–1000 位
     * @param refId    关联对象 ID（考试 ID / 班级 ID 等），可为 null
     */
    void sendToClass(Long senderId, Long classId, String msgType, String title, String content, Long refId);

    /**
     * 向指定用户发送消息。
     *
     * @param senderId     发送人 ID
     * @param targetUserId 接收人 ID
     * @param msgType      消息类型，取 {@link com.exam.common.MsgType} 常量
     * @param title        标题，1–150 位
     * @param content      正文，1–1000 位
     * @param refId        关联对象 ID，可为 null
     */
    void sendToUser(Long senderId, Long targetUserId, String msgType, String title, String content, Long refId);

    /** 本人消息分页（必须带 userId 条件） */
    PageResult<MessageVO> pageMyMessages(Long userId, Integer page, Integer size, Integer unreadOnly);

    /** 未读数 = COUNT(*) WHERE user_id=? AND is_read=0 */
    int countUnread(Long userId);

    /** 标记单条已读（必须校验消息确实投递给了本人） */
    void markRead(Long userId, Long messageId);

    /** 全部标记已读，返回影响行数 */
    int markAllRead(Long userId);
}

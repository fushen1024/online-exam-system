package com.exam.mapper;

import com.exam.entity.MessageRead;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 消息已读状态 Mapper（M1 归属）。
 */
public interface MessageReadMapper {

    /** 发布消息时为每个目标用户插入一条未读记录 */
    int batchInsert(@Param("list") List<MessageRead> list);

    int insert(MessageRead record);

    /** 未读数 = COUNT(*) WHERE user_id=? AND is_read=0 */
    int countUnread(@Param("userId") Long userId);

    /** 标记单条已读：必须带 user_id 条件 */
    int markRead(@Param("messageId") Long messageId,
                 @Param("userId") Long userId,
                 @Param("readAt") LocalDateTime readAt);

    /** 全部标记已读：必须带 user_id 条件 */
    int markAllRead(@Param("userId") Long userId, @Param("readAt") LocalDateTime readAt);

    /** 消息是否存在该用户的投递记录（防越权标记他人消息） */
    int countByMessageAndUser(@Param("messageId") Long messageId, @Param("userId") Long userId);
}

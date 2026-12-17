package com.exam.mapper;

import com.exam.entity.Message;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 消息 Mapper（M1 归属）。
 */
public interface MessageMapper {

    int insert(Message message);

    Message selectById(@Param("id") Long id);

    /** 学生消息列表（分页）：以 message_read 为准，只返回发给本人的消息 */
    List<Message> selectByUserPage(@Param("userId") Long userId,
                                   @Param("unreadOnly") Integer unreadOnly,
                                   @Param("offset") int offset,
                                   @Param("size") int size);

    long countByUser(@Param("userId") Long userId, @Param("unreadOnly") Integer unreadOnly);
}

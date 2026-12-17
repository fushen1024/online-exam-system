package com.exam.dto.message;

import lombok.Data;

/**
 * 未读消息数。
 */
@Data
public class UnreadCountVO {

    private int unreadCount;

    public static UnreadCountVO of(int count) {
        UnreadCountVO vo = new UnreadCountVO();
        vo.setUnreadCount(count);
        return vo;
    }
}

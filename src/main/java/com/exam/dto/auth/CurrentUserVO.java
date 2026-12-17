package com.exam.dto.auth;

import lombok.Data;

/**
 * 当前登录用户信息（GET /auth/me）。
 */
@Data
public class CurrentUserVO {

    private Long userId;
    private String username;
    private String realName;
    private String studentNo;
    private String role;
}

package com.exam.dto.auth;

import lombok.Data;

/**
 * 登录请求。
 */
@Data
public class LoginRequest {

    /** 学号 / 工号 */
    private String username;

    private String password;

    /** STUDENT / TEACHER / ADMIN */
    private String role;
}

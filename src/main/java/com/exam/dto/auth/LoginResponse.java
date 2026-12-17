package com.exam.dto.auth;

import lombok.Data;

/**
 * 登录成功响应（docs/03 2.1）。
 */
@Data
public class LoginResponse {

    private Long userId;
    private String username;
    private String realName;
    private String studentNo;
    private String role;
    /** 登录后跳转路径，如 /student/home */
    private String redirect;
}

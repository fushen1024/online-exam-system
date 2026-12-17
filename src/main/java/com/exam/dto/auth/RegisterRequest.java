package com.exam.dto.auth;

import lombok.Data;

/**
 * 学生注册请求（docs/03 2.2）。
 */
@Data
public class RegisterRequest {

    /** 学号：4–30 位，全局唯一，同时作为登录名 */
    private String studentNo;

    /** 姓名：2–50 位，不含 HTML 标签 */
    private String realName;

    /** 密码：≥ 6 位 */
    private String password;

    /** 确认密码，须与 password 一致 */
    private String confirmPassword;
}

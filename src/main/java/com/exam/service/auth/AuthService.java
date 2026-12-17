package com.exam.service.auth;

import com.exam.dto.auth.ChangePasswordRequest;
import com.exam.dto.auth.LoginRequest;
import com.exam.dto.auth.LoginResponse;
import com.exam.dto.auth.RegisterRequest;

/**
 * 认证服务（登录 / 注册 / 改密码）。
 */
public interface AuthService {

    /**
     * 登录。失败 5 次锁定 10 分钟（按账号维度）。
     * 成功与失败均写入 sys_login_log。
     */
    LoginResponse login(LoginRequest request, String ip, String userAgent);

    /** 学生注册，返回新账号 ID */
    Long register(RegisterRequest request);

    /** 修改本人密码 */
    void changePassword(Long userId, ChangePasswordRequest request);
}

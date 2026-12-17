package com.exam.dto.auth;

import lombok.Data;

/**
 * 修改本人密码请求。
 */
@Data
public class ChangePasswordRequest {

    private String oldPassword;

    /** 新密码：≥ 6 位 */
    private String newPassword;

    /** 确认密码（可为空；非空时须与 newPassword 一致） */
    private String confirmPassword;
}

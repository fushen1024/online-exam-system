package com.exam.dto.auth;

import lombok.Data;

/**
 * 管理员新增教师请求（docs/03 3.1）。
 */
@Data
public class TeacherCreateRequest {

    /** 工号，唯一 */
    private String username;

    /** 姓名 */
    private String realName;

    /** 初始密码，≥ 6 位 */
    private String password;
}

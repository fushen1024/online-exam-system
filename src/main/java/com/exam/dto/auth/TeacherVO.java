package com.exam.dto.auth;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 教师列表项（管理员端）。不含密码哈希。
 */
@Data
public class TeacherVO {

    private Long id;
    /** 工号 */
    private String username;
    private String realName;
    /** 1 启用 / 0 停用 */
    private Integer enabled;
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;
}

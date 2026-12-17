package com.exam.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 账号（管理员 / 教师 / 学生）。表 sys_user。
 */
@Data
public class SysUser {

    private Long id;
    /** 登录名：学生=学号，教师/管理员=工号 */
    private String username;
    /** BCrypt 哈希 */
    private String passwordHash;
    /** 姓名（用于水印与成绩单） */
    private String realName;
    /** 学号（学生必填），用于水印 */
    private String studentNo;
    /** ADMIN / TEACHER / STUDENT */
    private String role;
    private String phone;
    private String email;
    /** 1 启用 / 0 停用 */
    private Integer enabled;
    /** 连续登录失败次数 */
    private Integer failCount;
    /** 锁定截止时间 */
    private LocalDateTime lockUntil;
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public boolean isActive() {
        return enabled != null && enabled == 1;
    }
}

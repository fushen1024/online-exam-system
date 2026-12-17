package com.exam.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 登录日志。表 sys_login_log。
 */
@Data
public class SysLoginLog {

    private Long id;
    /** 账号不存在时为 NULL */
    private Long userId;
    private String username;
    private Integer success;
    private String ip;
    private String userAgent;
    private LocalDateTime createdAt;
}

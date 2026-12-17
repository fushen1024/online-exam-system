package com.exam.dto.auth;

import lombok.Data;

/**
 * 批量导入学生名单时的账号处理结果。
 */
@Data
public class StudentAccountResult {

    private Long userId;

    /** 本次是否新建了账号 */
    private boolean created;

    /** 新建账号的初始密码明文（仅导入报告内部使用，不回传前端） */
    private String initialPassword;

    public static StudentAccountResult of(Long userId, boolean created, String initialPassword) {
        StudentAccountResult r = new StudentAccountResult();
        r.setUserId(userId);
        r.setCreated(created);
        r.setInitialPassword(initialPassword);
        return r;
    }
}

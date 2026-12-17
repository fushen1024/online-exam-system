package com.exam.service.auth;

import com.exam.common.BizException;

import java.util.regex.Pattern;

/**
 * 账号类字段校验（登录名 / 学号 / 姓名 / 密码）。
 */
public final class AccountValidator {

    /** 学号：4–30 位字母、数字、下划线、短横线 */
    private static final Pattern STUDENT_NO = Pattern.compile("^[A-Za-z0-9_-]{4,30}$");

    /** 工号：2–50 位字母、数字、下划线、短横线 */
    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9_-]{2,50}$");

    /** 密码最小长度 */
    public static final int PASSWORD_MIN_LENGTH = 6;

    private AccountValidator() {
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }

    /** 校验学号并返回去空格后的值 */
    public static String requireStudentNo(String value) {
        String v = trim(value);
        if (v == null || v.isEmpty()) {
            throw BizException.badRequest("学号不能为空");
        }
        if (!STUDENT_NO.matcher(v).matches()) {
            throw BizException.badRequest("学号需为 4–30 位字母、数字或下划线");
        }
        return v;
    }

    /** 校验工号并返回去空格后的值 */
    public static String requireUsername(String value) {
        String v = trim(value);
        if (v == null || v.isEmpty()) {
            throw BizException.badRequest("工号不能为空");
        }
        if (!USERNAME.matcher(v).matches()) {
            throw BizException.badRequest("工号需为 2–50 位字母、数字或下划线");
        }
        return v;
    }

    /** 校验姓名：2–50 位，不含 HTML 标签（防止水印与页面注入） */
    public static String requireRealName(String value) {
        String v = trim(value);
        if (v == null || v.isEmpty()) {
            throw BizException.badRequest("姓名不能为空");
        }
        if (v.length() < 2 || v.length() > 50) {
            throw BizException.badRequest("姓名长度需为 2–50 位");
        }
        if (v.indexOf('<') >= 0 || v.indexOf('>') >= 0) {
            throw BizException.badRequest("姓名不能包含 HTML 标签");
        }
        return v;
    }

    /** 校验密码长度（≥ 6 位） */
    public static String requirePassword(String value, String label) {
        if (value == null || value.length() < PASSWORD_MIN_LENGTH) {
            throw BizException.badRequest(label + "长度不能少于 " + PASSWORD_MIN_LENGTH + " 位");
        }
        return value;
    }

    /** 校验确认密码 */
    public static void requireConfirm(String password, String confirmPassword) {
        if (confirmPassword == null || !confirmPassword.equals(password)) {
            throw BizException.badRequest("两次输入的密码不一致");
        }
    }
}

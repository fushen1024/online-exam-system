package com.exam.common;

/**
 * 角色枚举。
 */
public final class Role {

    private Role() {
    }

    public static final String ADMIN = "ADMIN";
    public static final String TEACHER = "TEACHER";
    public static final String STUDENT = "STUDENT";

    public static boolean isValid(String role) {
        return ADMIN.equalsIgnoreCase(role) || TEACHER.equalsIgnoreCase(role) || STUDENT.equalsIgnoreCase(role);
    }

    /** 角色对应的首页路径 */
    public static String homePath(String role) {
        if (ADMIN.equalsIgnoreCase(role)) {
            return "/admin/home";
        }
        if (TEACHER.equalsIgnoreCase(role)) {
            return "/teacher/home";
        }
        return "/student/home";
    }
}

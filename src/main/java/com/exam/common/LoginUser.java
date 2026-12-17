package com.exam.common;

import java.io.Serializable;

/**
 * 登录用户信息，存于 HttpSession（key 见 {@link Constants#SESSION_LOGIN_USER}）。
 */
public class LoginUser implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long userId;
    private String username;
    private String realName;
    private String studentNo;
    private String role;

    public LoginUser() {
    }

    public LoginUser(Long userId, String username, String realName, String studentNo, String role) {
        this.userId = userId;
        this.username = username;
        this.realName = realName;
        this.studentNo = studentNo;
        this.role = role;
    }

    public boolean isAdmin() {
        return Role.ADMIN.equalsIgnoreCase(role);
    }

    public boolean isTeacher() {
        return Role.TEACHER.equalsIgnoreCase(role);
    }

    public boolean isStudent() {
        return Role.STUDENT.equalsIgnoreCase(role);
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}

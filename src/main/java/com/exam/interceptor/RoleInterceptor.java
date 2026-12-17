package com.exam.interceptor;

import com.exam.common.ApiResponse;
import com.exam.common.ErrorCode;
import com.exam.common.LoginUser;
import com.exam.common.Role;
import com.exam.common.WebUtil;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 角色校验：URL 前缀必须与登录角色匹配（/admin/**、/teacher/**、/student/**），跨前缀返回 403。
 */
public class RoleInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        LoginUser user = WebUtil.currentUser();
        if (user == null) {
            WebUtil.writeJson(response, HttpServletResponse.SC_OK,
                    ApiResponse.fail(ErrorCode.UNAUTHORIZED, "登录已过期，请重新登录"));
            return false;
        }
        String uri = WebUtil.requestPath(request);
        String required;
        if (uri.startsWith("/admin/")) {
            required = Role.ADMIN;
        } else if (uri.startsWith("/teacher/")) {
            required = Role.TEACHER;
        } else if (uri.startsWith("/student/")) {
            required = Role.STUDENT;
        } else {
            return true;
        }
        if (!required.equalsIgnoreCase(user.getRole())) {
            if (WebUtil.expectsJson(request)) {
                WebUtil.writeJson(response, HttpServletResponse.SC_OK,
                        ApiResponse.fail(ErrorCode.FORBIDDEN, "无权访问该资源"));
            } else {
                try {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN);
                } catch (Exception ignored) {
                    // ignore
                }
            }
            return false;
        }
        return true;
    }
}

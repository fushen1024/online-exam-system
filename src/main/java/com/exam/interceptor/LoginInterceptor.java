package com.exam.interceptor;

import com.exam.common.ApiResponse;
import com.exam.common.ErrorCode;
import com.exam.common.LoginUser;
import com.exam.common.WebUtil;
import com.exam.mapper.SysUserMapper;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 登录态校验：Session 中必须存在 {@link LoginUser}。
 * AJAX 请求返回 401 JSON，页面请求重定向到登录页。
 */
public class LoginInterceptor implements HandlerInterceptor {
    private final SysUserMapper sysUserMapper;

    public LoginInterceptor(SysUserMapper sysUserMapper) {
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        LoginUser user = WebUtil.currentUser();
        if (user != null && sysUserMapper.countEnabledByIdAndRole(user.getUserId(), user.getRole()) != 1) {
            WebUtil.clearLoginUser(request.getSession(false), user.getRole());
            user = null;
        }
        if (user != null) {
            request.setAttribute("currentUser", user);
            request.setAttribute("csrfToken", WebUtil.csrfToken());
            return true;
        }
        if (WebUtil.expectsJson(request)) {
            WebUtil.writeJson(response, HttpServletResponse.SC_OK,
                    ApiResponse.fail(ErrorCode.UNAUTHORIZED, "登录已过期，请重新登录"));
        } else {
            try {
                response.sendRedirect(request.getContextPath() + "/login");
            } catch (Exception ignored) {
                // ignore
            }
        }
        return false;
    }
}

package com.exam.interceptor;

import com.exam.common.ApiResponse;
import com.exam.common.Constants;
import com.exam.common.ErrorCode;
import com.exam.common.WebUtil;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * CSRF 校验：所有 POST 请求必须携带 {@code X-CSRF-Token} 请求头（或 {@code _csrf} 参数），
 * 值必须与 Session 中的令牌一致。
 */
public class CsrfInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        // 登录与注册接口在建立 Session 前提交，不做 CSRF 校验（Session 尚未持有令牌）
        String uri = WebUtil.requestPath(request);
        if (uri.startsWith("/auth/login") || uri.startsWith("/auth/register")) {
            return true;
        }
        String token = request.getHeader(Constants.CSRF_HEADER);
        if (token == null || token.isBlank()) {
            token = request.getParameter(Constants.CSRF_PARAM);
        }
        if (!WebUtil.csrfMatches(token)) {
            WebUtil.writeJson(response, HttpServletResponse.SC_OK,
                    ApiResponse.fail(ErrorCode.FORBIDDEN, "请求校验失败，请刷新页面后重试"));
            return false;
        }
        return true;
    }
}

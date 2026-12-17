package com.exam.common;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Web 层工具：登录态读写、CSRF 令牌、JSON 输出、客户端 IP。
 */
public final class WebUtil {

    private WebUtil() {
    }

    // ================= 当前请求 =================

    public static HttpServletRequest currentRequest() {
        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs == null ? null : attrs.getRequest();
    }

    public static HttpServletResponse currentResponse() {
        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs == null ? null : attrs.getResponse();
    }

    public static HttpSession currentSession(boolean create) {
        HttpServletRequest request = currentRequest();
        return request == null ? null : request.getSession(create);
    }

    // ================= 登录态 =================

    /**
     * 当前请求语境下的登录用户。
     * <p>
     * 为支持同一浏览器（同一 JSESSIONID）同时登录教师端与学生端，Session 中以角色为 key
     * 保存多个 {@link LoginUser}。此处根据请求路径前缀（/teacher/** -> TEACHER、
     * /student/** -> STUDENT、/admin/** -> ADMIN）返回对应角色的用户；
     * 无角色前缀的公共路径（如 /、/auth/me）回退到最后登录的角色。
     */
    @SuppressWarnings("unchecked")
    public static LoginUser currentUser() {
        HttpSession session = currentSession(false);
        if (session == null) {
            return null;
        }
        Object obj = session.getAttribute(Constants.SESSION_LOGIN_USER);
        if (!(obj instanceof Map)) {
            // 兼容旧的单用户 Session 结构
            return obj instanceof LoginUser ? (LoginUser) obj : null;
        }
        Map<String, LoginUser> users = (Map<String, LoginUser>) obj;
        if (users.isEmpty()) {
            return null;
        }
        String requiredRole = roleOfCurrentRequest();
        if (requiredRole != null) {
            return users.get(requiredRole);
        }
        Object lastRole = session.getAttribute(Constants.SESSION_LAST_ROLE);
        return lastRole instanceof String ? users.get(lastRole) : null;
    }

    /** 依据当前请求路径推断角色；非角色前缀路径返回 null */
    private static String roleOfCurrentRequest() {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            return null;
        }
        String path = requestPath(request);
        if (path.startsWith("/admin/")) {
            return Role.ADMIN;
        }
        if (path.startsWith("/teacher/")) {
            return Role.TEACHER;
        }
        if (path.startsWith("/student/")) {
            return Role.STUDENT;
        }
        return null;
    }

    public static Long currentUserId() {
        LoginUser user = currentUser();
        return user == null ? null : user.getUserId();
    }

    /** 必须已登录，否则抛 401 */
    public static LoginUser requireUser() {
        LoginUser user = currentUser();
        if (user == null) {
            throw BizException.unauthorized("登录已过期，请重新登录");
        }
        return user;
    }

    public static Long requireUserId() {
        return requireUser().getUserId();
    }

    @SuppressWarnings("unchecked")
    public static void setLoginUser(HttpSession session, LoginUser user) {
        if (session == null || user == null) {
            return;
        }
        Object obj = session.getAttribute(Constants.SESSION_LOGIN_USER);
        Map<String, LoginUser> users;
        if (obj instanceof Map) {
            users = (Map<String, LoginUser>) obj;
        } else {
            // 首次登录：新建按角色存储的结构
            users = new LinkedHashMap<>();
            session.setAttribute(Constants.SESSION_LOGIN_USER, users);
        }
        users.put(user.getRole(), user);
        session.setAttribute(Constants.SESSION_LAST_ROLE, user.getRole());
        // CSRF 令牌是 per-session 的：登录第二个角色时若已存在令牌则保留，
        // 否则先登录角色已打开页面里的令牌会失效。
        if (session.getAttribute(Constants.SESSION_CSRF_TOKEN) == null) {
            session.setAttribute(Constants.SESSION_CSRF_TOKEN, UUID.randomUUID().toString().replace("-", ""));
        }
    }

    /**
     * 登出：只清除指定角色的登录态；若该 Session 还有其他角色在线，则保留 Session，
     * 并把「最后登录角色」切换到剩余角色之一。全部角色都登出时才移除登录态标记。
     */
    @SuppressWarnings("unchecked")
    public static void clearLoginUser(HttpSession session, String role) {
        if (session == null) {
            return;
        }
        Object obj = session.getAttribute(Constants.SESSION_LOGIN_USER);
        if (obj instanceof LoginUser) {
            // 兼容旧结构：单用户直接清空
            session.removeAttribute(Constants.SESSION_LOGIN_USER);
            session.removeAttribute(Constants.SESSION_CSRF_TOKEN);
            session.removeAttribute(Constants.SESSION_LAST_ROLE);
            return;
        }
        if (!(obj instanceof Map)) {
            return;
        }
        Map<String, LoginUser> users = (Map<String, LoginUser>) obj;
        if (role != null) {
            users.remove(role);
        } else {
            users.clear();
        }
        Object lastRole = session.getAttribute(Constants.SESSION_LAST_ROLE);
        if (users.isEmpty()) {
            session.removeAttribute(Constants.SESSION_LOGIN_USER);
            session.removeAttribute(Constants.SESSION_CSRF_TOKEN);
            session.removeAttribute(Constants.SESSION_LAST_ROLE);
        } else if (lastRole == null || !users.containsKey(lastRole)) {
            session.setAttribute(Constants.SESSION_LAST_ROLE, users.keySet().iterator().next());
        }
    }

    // ================= CSRF =================

    public static String csrfToken() {
        HttpSession session = currentSession(true);
        if (session == null) {
            return null;
        }
        Object token = session.getAttribute(Constants.SESSION_CSRF_TOKEN);
        if (token == null) {
            String generated = UUID.randomUUID().toString().replace("-", "");
            session.setAttribute(Constants.SESSION_CSRF_TOKEN, generated);
            return generated;
        }
        return String.valueOf(token);
    }

    public static boolean csrfMatches(String provided) {
        HttpSession session = currentSession(false);
        if (session == null || provided == null || provided.isBlank()) {
            return false;
        }
        Object token = session.getAttribute(Constants.SESSION_CSRF_TOKEN);
        return token != null && String.valueOf(token).equals(provided);
    }

    // ================= JSON 输出 =================

    /** 直接写出 JSON（用于拦截器、过滤器等无法走 @ResponseBody 的场景） */
    public static void writeJson(HttpServletResponse response, int httpStatus, ApiResponse<?> body) {
        try {
            response.setStatus(httpStatus);
            response.setCharacterEncoding("UTF-8");
            response.setContentType("application/json;charset=UTF-8");
            PrintWriter writer = response.getWriter();
            writer.write(JacksonObjectMapperFactory.shared().writeValueAsString(body));
            writer.flush();
        } catch (IOException ignored) {
            // 响应已提交时无法再写，忽略
        }
    }

    // ================= 客户端信息 =================

    public static String clientIp(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }
        String[] headers = {"X-Forwarded-For", "X-Real-IP", "Proxy-Client-IP", "WL-Proxy-Client-IP"};
        for (String header : headers) {
            String value = request.getHeader(header);
            if (value != null && !value.isBlank() && !"unknown".equalsIgnoreCase(value)) {
                int comma = value.indexOf(',');
                return comma > 0 ? value.substring(0, comma).trim() : value.trim();
            }
        }
        return request.getRemoteAddr();
    }

    public static String userAgent(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String ua = request.getHeader("User-Agent");
        if (ua == null) {
            return null;
        }
        return ua.length() > 255 ? ua.substring(0, 255) : ua;
    }

    /** 去掉上下文路径后的请求路径（部署为 ROOT 时即 requestURI） */
    public static String requestPath(HttpServletRequest request) {
        if (request == null) {
            return "";
        }
        String uri = request.getRequestURI();
        if (uri == null) {
            return "";
        }
        String context = request.getContextPath();
        if (context != null && !context.isEmpty() && uri.startsWith(context)) {
            uri = uri.substring(context.length());
        }
        return uri.isEmpty() ? "/" : uri;
    }

    /**
     * 判断请求是否期望 JSON 响应。
     * <p>
     * 判定优先级：明确的 JSON 接口路径 → {@code X-Requested-With} 请求头 → {@code Accept} 头。
     * <b>不再按 /detail、/stat、/page 等后缀猜测</b>，因为这些后缀同时被页面路由使用
     * （如 {@code /teacher/exam/detail}、{@code /teacher/grade/detail} 是页面）。
     * 前端 {@code Exam.get/post} 与原生 fetch 均携带 {@code X-Requested-With} 头。
     */
    public static boolean expectsJson(HttpServletRequest request) {
        if (request == null) {
            return false;
        }
        String uri = requestPath(request);

        // 1. 明确的 JSON 接口
        if (uri.startsWith("/auth/") && !uri.endsWith("/change-password")) {
            return true;
        }
        if (uri.startsWith("/student/proctor/")) {
            return true;
        }
        if ("/student/exam/paper".equals(uri)) {
            return true;
        }
        if ("/teacher/monitor/board-data".equals(uri)
                || "/teacher/monitor/logs".equals(uri)
                || "/teacher/monitor/records".equals(uri)
                || "/teacher/monitor/snapshots".equals(uri)) {
            return true;
        }

        // 2. AJAX 请求头
        String xhr = request.getHeader("X-Requested-With");
        if ("XMLHttpRequest".equalsIgnoreCase(xhr)) {
            return true;
        }

        // 3. 请求体为 JSON（@RequestBody 接口）必然是接口调用，异常也应返回 JSON
        String contentType = request.getContentType();
        if (contentType != null && contentType.toLowerCase().startsWith("application/json")) {
            return true;
        }

        // 4. Accept 头（浏览器页面导航会带 text/html，需排除）
        String accept = request.getHeader("Accept");
        return accept != null
                && accept.contains("application/json")
                && !accept.contains("text/html");
    }
}

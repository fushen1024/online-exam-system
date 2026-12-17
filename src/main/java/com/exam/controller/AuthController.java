package com.exam.controller;

import com.exam.common.ApiResponse;
import com.exam.common.LoginUser;
import com.exam.common.Role;
import com.exam.common.WebUtil;
import com.exam.dto.auth.ChangePasswordRequest;
import com.exam.dto.auth.CurrentUserVO;
import com.exam.dto.auth.LoginRequest;
import com.exam.dto.auth.LoginResponse;
import com.exam.dto.auth.RegisterRequest;
import com.exam.service.auth.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 认证与公共入口（登录 / 注册 / 登出 / 改密码 / 当前用户）。
 * <p>
 * 注意：{@code /auth/**}、{@code /}、{@code /login}、{@code /register}
 * 均在 LoginInterceptor 的放行列表中，需要登录态的接口在此自行校验。
 */
@Controller
public class AuthController {

    private final AuthService authService;

    @Autowired
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** 首页：已登录跳角色首页，否则跳登录页 */
    @GetMapping("/")
    public String root() {
        LoginUser user = WebUtil.currentUser();
        if (user == null) {
            return "redirect:/login";
        }
        return "redirect:" + Role.homePath(user.getRole());
    }

    @GetMapping("/login")
    public String loginPage(Model model, @RequestParam(value = "username", required = false) String username) {
        model.addAttribute("pageTitle", "登录");
        model.addAttribute("csrfToken", WebUtil.csrfToken());
        model.addAttribute("username", username);
        return "login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("pageTitle", "学生注册");
        model.addAttribute("csrfToken", WebUtil.csrfToken());
        return "register";
    }

    /** 登录：成功写入 Session 并返回角色首页路径 */
    @PostMapping("/auth/login")
    @ResponseBody
    public ApiResponse<LoginResponse> login(LoginRequest request, HttpServletRequest servletRequest) {
        LoginResponse resp = authService.login(request,
                WebUtil.clientIp(servletRequest), WebUtil.userAgent(servletRequest));

        // 防会话固定：用 changeSessionId 轮换 ID，而不是 invalidate 整个 Session。
        // 这样同一浏览器已登录的其他角色（如教师端）会话不会被销毁，可两端同时在线。
        HttpSession session = servletRequest.getSession(true);
        servletRequest.changeSessionId();
        LoginUser loginUser = new LoginUser(resp.getUserId(), resp.getUsername(),
                resp.getRealName(), resp.getStudentNo(), resp.getRole());
        WebUtil.setLoginUser(session, loginUser);
        return ApiResponse.ok(resp);
    }

    /** 学生注册：学号 + 姓名 + 密码 */
    @PostMapping("/auth/register")
    @ResponseBody
    public ApiResponse<Map<String, Object>> register(RegisterRequest request) {
        Long userId = authService.register(request);
        Map<String, Object> data = new HashMap<>();
        data.put("userId", userId);
        data.put("redirect", "/login");
        return ApiResponse.ok("注册成功，请使用学号登录", data);
    }

    /**
     * 登出：支持同一浏览器多角色共存。
     * 传 role 时只清除该角色（教师端/学生端各自退出互不影响）；
     * 不传 role 时清除全部登录态，兼容原有调用。
     */
    @GetMapping("/auth/logout")
    public String logout(HttpServletRequest request,
                         @RequestParam(value = "role", required = false) String role) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return "redirect:/login";
        }
        WebUtil.clearLoginUser(session, role);
        // 若同浏览器还有另一角色在线，跳到其首页，避免演示时被迫回登录页
        LoginUser remaining = WebUtil.currentUser();
        if (remaining != null) {
            return "redirect:" + Role.homePath(remaining.getRole());
        }
        session.invalidate();
        return "redirect:/login";
    }

    /** Legacy bookmarks may open the last signed-in role, but cannot change a password directly. */
    @GetMapping("/auth/change-password")
    public String legacyChangePasswordPage() {
        LoginUser user = WebUtil.currentUser();
        if (user == null || !Role.isValid(user.getRole())) {
            return "redirect:/login";
        }
        return "redirect:/" + user.getRole().toLowerCase(Locale.ROOT) + "/change-password";
    }

    @GetMapping({"/admin/change-password", "/teacher/change-password", "/student/change-password"})
    public String changePasswordPage(Model model, HttpServletRequest request) {
        LoginUser user = WebUtil.currentUser();
        if (user == null) {
            return "redirect:/login";
        }
        request.setAttribute("currentUser", user);
        model.addAttribute("pageTitle", "修改密码");
        model.addAttribute("csrfToken", WebUtil.csrfToken());
        return "change-password";
    }

    /** 修改本人密码 */
    @PostMapping({"/admin/change-password", "/teacher/change-password", "/student/change-password"})
    @ResponseBody
    public ApiResponse<Void> changePassword(ChangePasswordRequest request, HttpServletRequest servletRequest) {
        LoginUser user = WebUtil.requireUser();
        authService.changePassword(user.getUserId(), request);
        HttpSession session = servletRequest.getSession(false);
        WebUtil.clearLoginUser(session, user.getRole());
        return ApiResponse.ok("密码修改成功", null);
    }

    /** 当前登录用户信息 */
    @GetMapping("/auth/me")
    @ResponseBody
    public ApiResponse<CurrentUserVO> me() {
        LoginUser user = WebUtil.requireUser();
        CurrentUserVO vo = new CurrentUserVO();
        vo.setUserId(user.getUserId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setStudentNo(user.getStudentNo());
        vo.setRole(user.getRole());
        return ApiResponse.ok(vo);
    }
}

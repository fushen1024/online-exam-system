package com.exam.controller.admin;

import com.exam.common.ApiResponse;
import com.exam.common.LoginUser;
import com.exam.common.PageResult;
import com.exam.common.WebUtil;
import com.exam.dto.auth.TeacherCreateRequest;
import com.exam.dto.auth.TeacherVO;
import com.exam.service.user.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.HashMap;
import java.util.Map;

/**
 * 管理员端：教师账号管理（F-10 ~ F-13）。
 */
@Controller
@RequestMapping("/admin/teacher")
public class TeacherController {

    private final UserService userService;

    @Autowired
    public TeacherController(UserService userService) {
        this.userService = userService;
    }

    /** 教师列表页 */
    @GetMapping("/list")
    public String list(Model model) {
        model.addAttribute("pageTitle", "教师管理");
        return "admin/teacher-list";
    }

    /** 教师列表 JSON（分页 + 按姓名/工号搜索 + 状态筛选） */
    @GetMapping("/page")
    @ResponseBody
    public ApiResponse<PageResult<TeacherVO>> page(@RequestParam(value = "keyword", required = false) String keyword,
                                                   @RequestParam(value = "enabled", required = false) Integer enabled,
                                                   @RequestParam(value = "page", required = false) Integer page,
                                                   @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(userService.pageTeachers(keyword, enabled, page, size));
    }

    /** 新增教师（工号、姓名、初始密码） */
    @PostMapping("/create")
    @ResponseBody
    public ApiResponse<TeacherVO> create(TeacherCreateRequest request) {
        return ApiResponse.ok("教师账号创建成功", userService.createTeacher(request));
    }

    /** 启用 / 停用教师 */
    @PostMapping("/toggle")
    @ResponseBody
    public ApiResponse<TeacherVO> toggle(@RequestParam("id") Long id,
                                         @RequestParam(value = "enabled", required = false) Integer enabled) {
        TeacherVO vo = userService.toggleTeacher(id, enabled);
        return ApiResponse.ok(vo.getEnabled() != null && vo.getEnabled() == 1 ? "已启用该教师账号" : "已停用该教师账号", vo);
    }

    /** 重置教师密码为初始值 */
    @PostMapping("/reset-password")
    @ResponseBody
    public ApiResponse<Map<String, Object>> resetPassword(@RequestParam("id") Long id) {
        LoginUser admin = WebUtil.requireUser();
        String plain = userService.resetTeacherPassword(admin.getUserId(), id);
        Map<String, Object> data = new HashMap<>();
        data.put("id", id);
        data.put("initialPassword", plain);
        return ApiResponse.ok("密码已重置为：" + plain, data);
    }
}

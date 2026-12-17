package com.exam.controller.admin;

import com.exam.common.ApiResponse;
import com.exam.common.Role;
import com.exam.dto.auth.AdminOverviewVO;
import com.exam.mapper.ClassQueryMapper;
import com.exam.mapper.ExamMapper;
import com.exam.mapper.ScreenRecordMapper;
import com.exam.service.user.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 管理员端：全局概览。
 */
@Controller
@RequestMapping("/admin")
public class AdminHomeController {

    private final UserService userService;
    private final ClassQueryMapper classQueryMapper;
    private final ExamMapper examMapper;
    private final ScreenRecordMapper screenRecordMapper;

    @Autowired
    public AdminHomeController(UserService userService,
                               ClassQueryMapper classQueryMapper,
                               ExamMapper examMapper,
                               ScreenRecordMapper screenRecordMapper) {
        this.userService = userService;
        this.classQueryMapper = classQueryMapper;
        this.examMapper = examMapper;
        this.screenRecordMapper = screenRecordMapper;
    }

    /** 概览页 */
    @GetMapping("/home")
    public String home(Model model) {
        model.addAttribute("pageTitle", "全局概览");
        model.addAttribute("overview", buildOverview());
        return "admin/home";
    }

    /** 全局统计 JSON */
    @GetMapping("/overview")
    @ResponseBody
    public ApiResponse<AdminOverviewVO> overview() {
        return ApiResponse.ok(buildOverview());
    }

    private AdminOverviewVO buildOverview() {
        AdminOverviewVO vo = new AdminOverviewVO();
        vo.setTeacherCount(userService.countByRole(Role.TEACHER));
        vo.setStudentCount(userService.countByRole(Role.STUDENT));
        vo.setClassCount(classQueryMapper.countAll());
        vo.setExamCount(examMapper.countAll());
        // 录屏存储占用：统计未删除分片的 file_size 之和
        vo.setRecordStorageBytes(screenRecordMapper.sumActiveFileSize());
        return vo;
    }
}

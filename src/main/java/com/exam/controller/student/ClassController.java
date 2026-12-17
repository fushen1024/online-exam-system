package com.exam.controller.student;

import com.exam.common.ApiResponse;
import com.exam.common.LoginUser;
import com.exam.common.WebUtil;
import com.exam.dto.clazz.JoinClassResult;
import com.exam.dto.clazz.StudentClassVO;
import com.exam.service.clazz.ClassService;
import com.exam.service.message.MessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;

/**
 * 学生端：我的班级（F-91 / F-92）。
 * <p>
 * 所有查询与变更均带 {@code student_id} 条件。
 * <p>
 * 显式指定 bean 名，避免与 {@code com.exam.controller.teacher.ClassController} 冲突。
 */
@Controller("studentClassController")
@RequestMapping("/student/class")
public class ClassController {

    private final ClassService classService;
    private final MessageService messageService;

    @Autowired
    public ClassController(ClassService classService, MessageService messageService) {
        this.classService = classService;
        this.messageService = messageService;
    }

    /** 我的班级列表页 */
    @GetMapping("/list")
    public String list(Model model) {
        LoginUser user = WebUtil.requireUser();
        List<StudentClassVO> classes = classService.listStudentClasses(user.getUserId());
        model.addAttribute("pageTitle", "我的班级");
        model.addAttribute("unreadCount", messageService.countUnread(user.getUserId()));
        model.addAttribute("classes", classes);
        return "student/class-list";
    }

    /** 凭 6 位班级码加入班级；已在班级中时提示，不算失败 */
    @PostMapping("/join")
    @ResponseBody
    public ApiResponse<JoinClassResult> join(@RequestParam("classCode") String classCode) {
        LoginUser user = WebUtil.requireUser();
        JoinClassResult result = classService.joinClass(user.getUserId(), classCode);
        if (!result.isJoined()) {
            return ApiResponse.ok("您已在班级「" + result.getClassName() + "」中，无需重复加入", result);
        }
        return ApiResponse.ok("成功加入班级「" + result.getClassName() + "」", result);
    }

    /** 退出班级 */
    @PostMapping("/quit")
    @ResponseBody
    public ApiResponse<Void> quit(@RequestParam("classId") Long classId) {
        LoginUser user = WebUtil.requireUser();
        classService.quitClass(user.getUserId(), classId);
        return ApiResponse.ok("已退出该班级", null);
    }
}

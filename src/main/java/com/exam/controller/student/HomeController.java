package com.exam.controller.student;

import com.exam.common.LoginUser;
import com.exam.common.WebUtil;
import com.exam.dto.clazz.StudentClassVO;
import com.exam.service.clazz.ClassService;
import com.exam.service.message.MessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

/**
 * 学生端：首页。
 * <p>
 * 显式指定 bean 名，避免与 {@code com.exam.controller.teacher.HomeController} 冲突。
 */
@Controller("studentHomeController")
@RequestMapping("/student")
public class HomeController {

    private final ClassService classService;
    private final MessageService messageService;

    @Autowired
    public HomeController(ClassService classService, MessageService messageService) {
        this.classService = classService;
        this.messageService = messageService;
    }

    @GetMapping("/home")
    public String home(Model model) {
        LoginUser user = WebUtil.requireUser();
        List<StudentClassVO> classes = classService.listStudentClasses(user.getUserId());

        model.addAttribute("pageTitle", "我的首页");
        model.addAttribute("unreadCount", messageService.countUnread(user.getUserId()));
        model.addAttribute("classCount", classes.size());
        model.addAttribute("classes", classes);
        return "student/home";
    }
}

package com.exam.controller.teacher;

import com.exam.common.ExamStatus;
import com.exam.common.LoginUser;
import com.exam.common.WebUtil;
import com.exam.entity.Exam;
import com.exam.mapper.ExamMapper;
import com.exam.service.clazz.ClassService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

/**
 * 教师端：工作台首页。
 * <p>
 * 显式指定 bean 名，避免与 {@code com.exam.controller.student.HomeController} 冲突。
 */
@Controller("teacherHomeController")
@RequestMapping("/teacher")
public class HomeController {

    private final ClassService classService;
    private final ExamMapper examMapper;

    @Autowired
    public HomeController(ClassService classService, ExamMapper examMapper) {
        this.classService = classService;
        this.examMapper = examMapper;
    }

    @GetMapping("/home")
    public String home(Model model) {
        LoginUser user = WebUtil.requireUser();
        Long teacherId = user.getUserId();

        // 考试统计一律带 teacher_id 条件
        List<Exam> allExams = examMapper.selectByTeacher(teacherId, null);
        List<Exam> ongoingExams = examMapper.selectByTeacher(teacherId, ExamStatus.ONGOING);

        model.addAttribute("pageTitle", "教师工作台");
        model.addAttribute("classCount", classService.countMyClasses(teacherId));
        model.addAttribute("studentCount", classService.countMyStudents(teacherId));
        model.addAttribute("examCount", allExams == null ? 0 : allExams.size());
        model.addAttribute("ongoingExamCount", ongoingExams == null ? 0 : ongoingExams.size());
        return "teacher/home";
    }
}

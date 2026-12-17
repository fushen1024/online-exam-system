package com.exam.controller.student;

import com.exam.common.LoginUser;
import com.exam.common.WebUtil;
import com.exam.dto.grade.PaperGradeDetailVO;
import com.exam.dto.grade.StudentGradeVO;
import com.exam.service.grade.GradeService;
import com.exam.service.message.MessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 学生端：我的成绩（F-100）。
 * <p>
 * 仅在 {@code exam.grade_published = 1} 且本人试卷已提交时可见，
 * Service 层强制校验 {@code paper.student_id == 当前学生}。
 * <p>
 * 显式指定 bean 名，避免与其他模块同名 Controller 冲突。
 */
@Controller("studentGradeController")
@RequestMapping("/student/grade")
public class GradeController {

    private final GradeService gradeService;
    private final MessageService messageService;

    @Autowired
    public GradeController(GradeService gradeService, MessageService messageService) {
        this.gradeService = gradeService;
        this.messageService = messageService;
    }

    /** 我的成绩列表 */
    @GetMapping("/list")
    public String list(Model model) {
        LoginUser user = WebUtil.requireUser();
        List<StudentGradeVO> grades = gradeService.listMyGrades(user.getUserId());
        model.addAttribute("pageTitle", "我的成绩");
        model.addAttribute("unreadCount", messageService.countUnread(user.getUserId()));
        model.addAttribute("grades", grades);
        return "student/grade-list";
    }

    /** 成绩详情：总分、各题得分、错题与解析；未发布时提示「成绩待发布」 */
    @GetMapping("/detail")
    public String detail(@RequestParam("examId") Long examId, Model model) {
        LoginUser user = WebUtil.requireUser();
        PaperGradeDetailVO detail = gradeService.getMyGradeDetail(user.getUserId(), examId);
        model.addAttribute("pageTitle", "成绩详情");
        model.addAttribute("unreadCount", messageService.countUnread(user.getUserId()));
        model.addAttribute("examId", examId);
        if (detail == null) {
            model.addAttribute("available", false);
            model.addAttribute("message", "成绩待发布");
        } else {
            model.addAttribute("available", true);
            model.addAttribute("detail", detail);
        }
        return "student/grade-detail";
    }
}

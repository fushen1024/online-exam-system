package com.exam.controller.student;

import com.exam.common.ApiResponse;
import com.exam.common.LoginUser;
import com.exam.common.PaperStatus;
import com.exam.common.WebUtil;
import com.exam.dto.studentexam.ExamCheckVO;
import com.exam.dto.studentexam.ExamResultVO;
import com.exam.dto.studentexam.ExamStartResult;
import com.exam.dto.studentexam.LocationCheckResult;
import com.exam.dto.studentexam.PaperVO;
import com.exam.dto.studentexam.SaveAnswerRequest;
import com.exam.dto.studentexam.SaveAnswerResult;
import com.exam.dto.studentexam.StudentExamListVO;
import com.exam.dto.studentexam.SubmitResult;
import com.exam.entity.ExamPaper;
import com.exam.interceptor.ExamGuardInterceptor;
import com.exam.service.message.MessageService;
import com.exam.service.studentexam.StudentExamService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;

/**
 * 学生端：我的考试与作答（F-93 ~ F-99）。
 * <p>
 * 所有接口统一从 {@link WebUtil#requireUser()} 取登录学生，
 * Service 层强制校验 {@code paper.student_id == 当前用户}。
 * <p>
 * {@code /paper}、{@code /save-answer}、{@code /submit} 由 {@code ExamGuardInterceptor}
 * 校验归属与状态，试卷实例通过 {@link ExamGuardInterceptor#currentPaper} 取。
 * <p>
 * 显式指定 bean 名，避免与 {@code com.exam.controller.teacher.ExamController} 冲突。
 */
@Controller("studentExamController")
@RequestMapping("/student/exam")
public class ExamController {

    private final StudentExamService studentExamService;
    private final MessageService messageService;

    @Autowired
    public ExamController(StudentExamService studentExamService, MessageService messageService) {
        this.studentExamService = studentExamService;
        this.messageService = messageService;
    }

    // ================= 页面 =================

    /** 我的考试（待参加 / 进行中 / 已结束 三栏） */
    @GetMapping("/list")
    public String list(Model model) {
        LoginUser user = WebUtil.requireUser();
        StudentExamListVO exams = studentExamService.listMyExams(user.getUserId());
        model.addAttribute("pageTitle", "我的考试");
        model.addAttribute("unreadCount", messageService.countUnread(user.getUserId()));
        model.addAttribute("exams", exams);
        return "student/exam-list";
    }

    /** 设备能力自检页（F-94） */
    @GetMapping("/check")
    public String check(@RequestParam("examId") Long examId, Model model) {
        LoginUser user = WebUtil.requireUser();
        ExamCheckVO info = studentExamService.getCheckInfo(user.getUserId(), examId);
        model.addAttribute("pageTitle", "考前设备自检");
        model.addAttribute("unreadCount", messageService.countUnread(user.getUserId()));
        model.addAttribute("info", info);
        return "student/exam-check";
    }

    /** 作答页（强制全屏 + 水印 + 录屏 + 抓拍）；已交卷直接跳结果页 */
    @GetMapping("/paper-page")
    public String paperPage(@RequestParam("paperId") Long paperId, Model model) {
        LoginUser user = WebUtil.requireUser();
        ExamPaper paper = studentExamService.requireOwnedPaper(user.getUserId(), paperId);
        if (!PaperStatus.IN_PROGRESS.equals(paper.getStatus())) {
            return "redirect:/student/exam/result?paperId=" + paper.getId();
        }
        model.addAttribute("pageTitle", "在线作答");
        model.addAttribute("paperId", paper.getId());
        model.addAttribute("paperNo", paper.getPaperNo());
        model.addAttribute("studentNo", user.getStudentNo());
        model.addAttribute("realName", user.getRealName());
        return "student/exam-paper";
    }

    /** 考试结果页（F-99） */
    @GetMapping("/result")
    public String result(@RequestParam("paperId") Long paperId, Model model) {
        LoginUser user = WebUtil.requireUser();
        ExamResultVO result = studentExamService.getResult(user.getUserId(), paperId);
        model.addAttribute("pageTitle", "考试结果");
        model.addAttribute("unreadCount", messageService.countUnread(user.getUserId()));
        model.addAttribute("result", result);
        return "student/exam-result";
    }

    // ================= AJAX =================

    /** 上报定位并由服务端做 Haversine 判定 */
    @PostMapping("/location")
    @ResponseBody
    public ApiResponse<LocationCheckResult> location(@RequestParam("examId") Long examId,
                                                     @RequestParam("latitude") Double latitude,
                                                     @RequestParam("longitude") Double longitude,
                                                     @RequestParam("accuracy") Double accuracy) {
        LoginUser user = WebUtil.requireUser();
        LocationCheckResult result = studentExamService.checkLocation(user.getUserId(), examId,
                latitude, longitude, accuracy);
        return ApiResponse.ok(result);
    }

    /** 开始考试（生成试卷实例 + 启动监考） */
    @PostMapping("/start")
    @ResponseBody
    public ApiResponse<ExamStartResult> start(@RequestParam("examId") Long examId) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok(studentExamService.startExam(user.getUserId(), examId));
    }

    /** 获取试卷内容（严禁包含答案类字段） */
    @GetMapping("/paper")
    @ResponseBody
    public ApiResponse<PaperVO> paper(HttpServletRequest request) {
        LoginUser user = WebUtil.requireUser();
        ExamPaper paper = ExamGuardInterceptor.currentPaper(request);
        return ApiResponse.ok(studentExamService.getPaper(user.getUserId(), paper.getId()));
    }

    /**
     * 自动保存答案（幂等 upsert）。
     * <p>
     * 必须携带 {@code paperId}（{@code ExamGuardInterceptor} 依赖该参数做归属校验），
     * 其余参数为 {@code paperQuestionId} / {@code answerChoice} / {@code answerText}。
     */
    @PostMapping("/save-answer")
    @ResponseBody
    public ApiResponse<SaveAnswerResult> saveAnswer(HttpServletRequest request,
                                                    SaveAnswerRequest body) {
        LoginUser user = WebUtil.requireUser();
        ExamPaper paper = ExamGuardInterceptor.currentPaper(request);
        return ApiResponse.ok(studentExamService.saveAnswer(user.getUserId(), paper.getId(), body));
    }

    /** 主动交卷（幂等：已交卷直接返回原结果） */
    @PostMapping("/submit")
    @ResponseBody
    public ApiResponse<SubmitResult> submit(HttpServletRequest request) {
        LoginUser user = WebUtil.requireUser();
        ExamPaper paper = ExamGuardInterceptor.currentPaper(request);
        SubmitResult result = studentExamService.submitPaper(user.getUserId(), paper.getId());
        return ApiResponse.ok(result.isNewlySubmitted() ? "交卷成功" : "您已交卷", result);
    }
}

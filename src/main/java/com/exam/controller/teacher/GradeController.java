package com.exam.controller.teacher;

import com.exam.common.ApiResponse;
import com.exam.common.LoginUser;
import com.exam.common.WebUtil;
import com.exam.dto.grade.GradeRowVO;
import com.exam.dto.grade.GradeStatVO;
import com.exam.dto.grade.PaperGradeDetailVO;
import com.exam.dto.grade.PublishResult;
import com.exam.dto.grade.ReviewRequest;
import com.exam.dto.llm.LlmBatchResult;
import com.exam.dto.llm.LlmOneResult;
import com.exam.entity.Exam;
import com.exam.service.exam.ExamService;
import com.exam.service.grade.GradeService;
import com.exam.service.llm.LlmGradeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletResponse;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 教师端：批改与成绩（F-80 ~ F-87）。
 * <p>
 * 所有接口统一从 {@link WebUtil#requireUser()} 取登录教师，
 * Service 层强制校验 {@code exam.teacher_id == 当前教师}。
 * <p>
 * 显式指定 bean 名，避免与其他模块同名 Controller 冲突。
 */
@Controller("teacherGradeController")
@RequestMapping("/teacher/grade")
public class GradeController {

    private final GradeService gradeService;
    private final LlmGradeService llmGradeService;
    private final ExamService examService;

    @Autowired
    public GradeController(GradeService gradeService,
                           LlmGradeService llmGradeService,
                           ExamService examService) {
        this.gradeService = gradeService;
        this.llmGradeService = llmGradeService;
        this.examService = examService;
    }

    // ================= 页面 =================

    /** 成绩列表页：学号、姓名、客观分、主观分、总分、切屏次数 */
    @GetMapping("/list")
    public String list(@RequestParam(value = "examId", required = false) Long examId, Model model) {
        LoginUser user = WebUtil.requireUser();
        model.addAttribute("pageTitle", "批改与成绩");
        model.addAttribute("exams", examService.listExams(user.getUserId(), null));
        model.addAttribute("llmAvailable", llmGradeService.isAvailable());

        if (examId != null) {
            Exam exam = examService.requireOwnedExam(user.getUserId(), examId);
            List<GradeRowVO> rows = gradeService.listGrades(user.getUserId(), examId);
            model.addAttribute("examId", examId);
            model.addAttribute("exam", exam);
            model.addAttribute("rows", rows);
        } else {
            model.addAttribute("examId", null);
            model.addAttribute("rows", null);
        }
        return "teacher/grade-list";
    }

    /** 某学生答卷详情 / 复核页 */
    @GetMapping("/detail")
    public String detail(@RequestParam("paperId") Long paperId, Model model) {
        LoginUser user = WebUtil.requireUser();
        PaperGradeDetailVO detail = gradeService.getPaperDetail(user.getUserId(), paperId);
        model.addAttribute("pageTitle", "答卷复核 - " + detail.getExamTitle());
        model.addAttribute("detail", detail);
        model.addAttribute("llmAvailable", llmGradeService.isAvailable());
        return "teacher/grade-review";
    }

    /** 成绩统计页 */
    @GetMapping("/stat-page")
    public String statPage(@RequestParam("examId") Long examId, Model model) {
        LoginUser user = WebUtil.requireUser();
        GradeStatVO stat = gradeService.stat(user.getUserId(), examId);
        model.addAttribute("pageTitle", "成绩统计 - " + stat.getExamTitle());
        model.addAttribute("stat", stat);
        return "teacher/grade-stat";
    }

    // ================= 查询 JSON =================

    /** 成绩统计 JSON */
    @GetMapping("/stat")
    @ResponseBody
    public ApiResponse<GradeStatVO> stat(@RequestParam("examId") Long examId) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok(gradeService.stat(user.getUserId(), examId));
    }

    // ================= 大模型批改 =================

    /** 批量调用大模型批改主观题（examId 必填，paperIds 可选，空则全班） */
    @PostMapping("/llm-batch")
    @ResponseBody
    public ApiResponse<LlmBatchResult> llmBatch(@RequestParam("examId") Long examId,
                                                @RequestParam(value = "paperIds", required = false) List<Long> paperIds) {
        LoginUser user = WebUtil.requireUser();
        LlmBatchResult result = llmGradeService.gradeBatch(user.getUserId(), examId, paperIds);
        String message = result.getFailed() > 0
                ? "批改完成：成功 " + result.getSuccess() + " 题，失败 " + result.getFailed() + " 题（已标记待人工批改）"
                : "批改完成：成功 " + result.getSuccess() + " 题";
        return ApiResponse.ok(message, result);
    }

    /** 单题重新批改（仅 teacher_reviewed = 0 时允许） */
    @PostMapping("/llm-one")
    @ResponseBody
    public ApiResponse<LlmOneResult> llmOne(@RequestParam("paperQuestionId") Long paperQuestionId) {
        LoginUser user = WebUtil.requireUser();
        LlmOneResult result = llmGradeService.gradeOne(user.getUserId(), paperQuestionId);
        return ApiResponse.ok(result.isEmptyAnswer() ? "该题未作答，已直接判 0 分" : "重新批改完成", result);
    }

    // ================= 复核 =================

    /** 教师复核 / 修改分数：ai_score 与 ai_comment 永不被覆盖 */
    @PostMapping("/review")
    @ResponseBody
    public ApiResponse<Void> review(ReviewRequest request) {
        LoginUser user = WebUtil.requireUser();
        gradeService.review(user.getUserId(), request);
        return ApiResponse.ok("已保存复核结果", null);
    }

    /** 撤销复核（撤销后可重新批改） */
    @PostMapping("/review/cancel")
    @ResponseBody
    public ApiResponse<Void> cancelReview(@RequestParam("paperQuestionId") Long paperQuestionId) {
        LoginUser user = WebUtil.requireUser();
        gradeService.cancelReview(user.getUserId(), paperQuestionId);
        return ApiResponse.ok("已撤销复核", null);
    }

    // ================= 发布与导出 =================

    /** 发布成绩（事务内推送成绩通知） */
    @PostMapping("/publish")
    @ResponseBody
    public ApiResponse<PublishResult> publish(@RequestParam("examId") Long examId) {
        LoginUser user = WebUtil.requireUser();
        PublishResult result = gradeService.publish(user.getUserId(), examId);
        return ApiResponse.ok(result.getMessage(), result);
    }

    /** 导出成绩为 Excel（.xlsx） */
    @GetMapping("/export")
    public void export(@RequestParam("examId") Long examId, HttpServletResponse response) throws Exception {
        LoginUser user = WebUtil.requireUser();
        Exam exam = examService.requireOwnedExam(user.getUserId(), examId);

        String fileName = "成绩-" + exam.getTitle() + ".xlsx";
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encoded);

        try (OutputStream out = response.getOutputStream()) {
            gradeService.exportExcel(user.getUserId(), examId, out);
            out.flush();
        }
    }
}

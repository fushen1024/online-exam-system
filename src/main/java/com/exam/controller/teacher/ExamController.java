package com.exam.controller.teacher;

import com.exam.common.ApiResponse;
import com.exam.common.LoginUser;
import com.exam.common.WebUtil;
import com.exam.dto.exam.ExamPublishResult;
import com.exam.dto.exam.ExamSaveRequest;
import com.exam.dto.exam.ExamVO;
import com.exam.dto.exam.PaperPreviewVO;
import com.exam.service.clazz.ClassService;
import com.exam.service.exam.ExamService;
import com.exam.service.rule.PaperRuleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 教师端：考试管理（F-60 ~ F-67）。
 * <p>
 * 所有查询与变更均带 {@code teacher_id} 条件；状态与操作的对应关系严格遵循 docs/04 3.3。
 * <p>
 * 显式指定 bean 名，避免与其他模块同名 Controller 冲突。
 */
@Controller("teacherExamController")
@RequestMapping("/teacher/exam")
public class ExamController {

    private final ExamService examService;
    private final PaperRuleService paperRuleService;
    private final ClassService classService;

    @Autowired
    public ExamController(ExamService examService,
                          PaperRuleService paperRuleService,
                          ClassService classService) {
        this.examService = examService;
        this.paperRuleService = paperRuleService;
        this.classService = classService;
    }

    // ================= 页面 =================

    /** 考试列表页（按状态筛选） */
    @GetMapping("/list")
    public String list(@RequestParam(value = "status", required = false) String status, Model model) {
        LoginUser user = WebUtil.requireUser();
        model.addAttribute("pageTitle", "考试管理");
        model.addAttribute("status", status == null || status.isBlank() ? "" : status.trim().toUpperCase());
        model.addAttribute("exams", examService.listExams(user.getUserId(), status));
        return "teacher/exam-list";
    }

    /** 发起考试页（带 id 时为编辑草稿） */
    @GetMapping("/create")
    public String create(@RequestParam(value = "id", required = false) Long id, Model model) {
        LoginUser user = WebUtil.requireUser();
        if (id != null) {
            // 校验归属，避免跨教师越权
            examService.requireOwnedExam(user.getUserId(), id);
        }
        model.addAttribute("pageTitle", id == null ? "发起考试" : "编辑考试");
        model.addAttribute("examId", id);
        model.addAttribute("classes", classService.listMyClasses(user.getUserId()));
        model.addAttribute("rules", paperRuleService.listRules(user.getUserId()));
        return "teacher/exam-create";
    }

    /** 考试详情页 */
    @GetMapping("/detail")
    public String detail(@RequestParam("id") Long id, Model model) {
        LoginUser user = WebUtil.requireUser();
        ExamVO exam = examService.getDetail(user.getUserId(), id);
        model.addAttribute("pageTitle", "考试详情 - " + exam.getTitle());
        model.addAttribute("exam", exam);
        return "teacher/exam-detail";
    }

    // ================= 查询 JSON =================

    /** 考试详情 JSON */
    @GetMapping("/info")
    @ResponseBody
    public ApiResponse<ExamVO> info(@RequestParam("id") Long id) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok(examService.getDetail(user.getUserId(), id));
    }

    /** 抽样预览样卷（调用 previewByRule，不写库） */
    @GetMapping("/preview")
    @ResponseBody
    public ApiResponse<PaperPreviewVO> preview(@RequestParam(value = "examId", required = false) Long examId,
                                               @RequestParam(value = "ruleId", required = false) Long ruleId) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok(examService.previewPaper(user.getUserId(), examId, ruleId));
    }

    // ================= 变更 =================

    /** 保存考试（草稿） */
    @PostMapping("/save")
    @ResponseBody
    public ApiResponse<ExamVO> save(ExamSaveRequest request) {
        LoginUser user = WebUtil.requireUser();
        boolean create = request == null || request.getId() == null;
        ExamVO saved = examService.saveExam(user.getUserId(), request);
        return ApiResponse.ok(create ? "考试已创建（草稿）" : "考试已保存", saved);
    }

    /** 发布考试（DRAFT → PUBLISHED，事务内推送考试通知） */
    @PostMapping("/publish")
    @ResponseBody
    public ApiResponse<ExamPublishResult> publish(@RequestParam("id") Long id) {
        LoginUser user = WebUtil.requireUser();
        ExamPublishResult result = examService.publishExam(user.getUserId(), id);
        return ApiResponse.ok(result.getMessage(), result);
    }

    /** 撤回（仅 PUBLISHED 且未开始） */
    @PostMapping("/withdraw")
    @ResponseBody
    public ApiResponse<Void> withdraw(@RequestParam("id") Long id) {
        LoginUser user = WebUtil.requireUser();
        examService.withdrawExam(user.getUserId(), id);
        return ApiResponse.ok("考试已撤回为草稿", null);
    }

    /** 提前结束（仅 ONGOING） */
    @PostMapping("/end")
    @ResponseBody
    public ApiResponse<Void> end(@RequestParam("id") Long id) {
        LoginUser user = WebUtil.requireUser();
        examService.endExam(user.getUserId(), id);
        return ApiResponse.ok("考试已提前结束", null);
    }
}

package com.exam.controller.teacher;

import com.exam.common.ApiResponse;
import com.exam.common.LoginUser;
import com.exam.common.PageResult;
import com.exam.common.WebUtil;
import com.exam.dto.question.ImportPreviewVO;
import com.exam.dto.question.ImportResultVO;
import com.exam.dto.question.QuestionBankFile;
import com.exam.dto.question.QuestionSaveRequest;
import com.exam.dto.question.QuestionStatVO;
import com.exam.dto.question.QuestionVO;
import com.exam.service.question.QuestionService;
import com.exam.service.questionexport.QuestionExportService;
import com.exam.service.questionimport.QuestionImportService;
import com.exam.service.questiontype.QuestionTypeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 教师端：题库管理（F-30 ~ F-37、F-40）。
 * <p>
 * 所有查询与变更均带 {@code teacher_id} 条件。
 * <p>
 * 显式指定 bean 名，避免与其他模块同名 Controller 冲突。
 */
@Controller("teacherQuestionController")
@RequestMapping("/teacher/question")
public class QuestionController {

    /** 导出文件名时间戳格式 */
    private static final DateTimeFormatter EXPORT_FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final QuestionService questionService;
    private final QuestionTypeService questionTypeService;
    private final QuestionImportService questionImportService;
    private final QuestionExportService questionExportService;

    @Autowired
    public QuestionController(QuestionService questionService,
                              QuestionTypeService questionTypeService,
                              QuestionImportService questionImportService,
                              QuestionExportService questionExportService) {
        this.questionService = questionService;
        this.questionTypeService = questionTypeService;
        this.questionImportService = questionImportService;
        this.questionExportService = questionExportService;
    }

    // ================= 页面 =================

    /** 题库列表页 */
    @GetMapping("/list")
    public String list(Model model) {
        LoginUser user = WebUtil.requireUser();
        model.addAttribute("pageTitle", "题库管理");
        model.addAttribute("types", questionTypeService.listEnabledTypes(user.getUserId()));
        return "teacher/question-list";
    }

    /** 新增 / 编辑题目页 */
    @GetMapping("/edit")
    public String edit(@RequestParam(value = "id", required = false) Long id, Model model) {
        LoginUser user = WebUtil.requireUser();
        if (id != null) {
            // 校验归属，避免跨教师越权
            questionService.requireOwnedQuestion(user.getUserId(), id);
        }
        model.addAttribute("pageTitle", id == null ? "新增题目" : "编辑题目");
        model.addAttribute("questionId", id);
        model.addAttribute("types", questionTypeService.listEnabledTypes(user.getUserId()));
        return "teacher/question-edit";
    }

    /** JSON 导入页 */
    @GetMapping("/import")
    public String importPage(Model model) {
        model.addAttribute("pageTitle", "题库 JSON 导入");
        return "teacher/question-import";
    }

    // ================= 查询 JSON =================

    /** 分页查询 JSON */
    @GetMapping("/page")
    @ResponseBody
    public ApiResponse<PageResult<QuestionVO>> page(@RequestParam(value = "page", required = false) Integer page,
                                                    @RequestParam(value = "size", required = false) Integer size,
                                                    @RequestParam(value = "typeId", required = false) Long typeId,
                                                    @RequestParam(value = "difficultyMin", required = false) Integer difficultyMin,
                                                    @RequestParam(value = "difficultyMax", required = false) Integer difficultyMax,
                                                    @RequestParam(value = "knowledge", required = false) String knowledge,
                                                    @RequestParam(value = "keyword", required = false) String keyword) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok(questionService.pageQuestions(user.getUserId(), typeId, difficultyMin,
                difficultyMax, knowledge, keyword, page, size));
    }

    /** 题目详情（含选项） */
    @GetMapping("/detail")
    @ResponseBody
    public ApiResponse<QuestionVO> detail(@RequestParam("id") Long id) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok(questionService.getDetail(user.getUserId(), id));
    }

    /** 各题型可用题量统计（组卷界面实时显示） */
    @GetMapping("/stat")
    @ResponseBody
    public ApiResponse<QuestionStatVO> stat() {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok(questionService.stat(user.getUserId()));
    }

    // ================= 变更 =================

    /** 新增题目 */
    @PostMapping("/create")
    @ResponseBody
    public ApiResponse<QuestionVO> create(QuestionSaveRequest request) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok("题目已创建", questionService.createQuestion(user.getUserId(), request));
    }

    /** 编辑题目 */
    @PostMapping("/update")
    @ResponseBody
    public ApiResponse<QuestionVO> update(QuestionSaveRequest request) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok("题目已保存", questionService.updateQuestion(user.getUserId(), request));
    }

    /** 批量软删除（enabled=0） */
    @PostMapping("/delete")
    @ResponseBody
    public ApiResponse<Map<String, Object>> delete(@RequestParam("ids") List<Long> ids) {
        LoginUser user = WebUtil.requireUser();
        int deleted = questionService.deleteQuestions(user.getUserId(), ids);
        Map<String, Object> data = new HashMap<>();
        data.put("deleted", deleted);
        return ApiResponse.ok("已删除 " + deleted + " 道题目", data);
    }

    // ================= 导入 =================

    /** JSON 导入（上传 + 解析 + 校验 + 预览，不入库） */
    @PostMapping("/import")
    @ResponseBody
    public ApiResponse<ImportPreviewVO> importFile(@RequestParam("file") MultipartFile file) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok(questionImportService.preview(user.getUserId(), file));
    }

    /** 确认入库（单事务） */
    @PostMapping("/import/confirm")
    @ResponseBody
    public ApiResponse<ImportResultVO> importConfirm(@RequestParam("importId") String importId) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok("导入完成", questionImportService.confirm(user.getUserId(), importId));
    }

    // ================= 导出 =================

    /** JSON 导出（下载文件） */
    @GetMapping("/export")
    public void export(@RequestParam(value = "typeId", required = false) String typeId,
                       @RequestParam(value = "questionId", required = false) Long questionId,
                       @RequestParam(value = "difficultyMin", required = false) Integer difficultyMin,
                       @RequestParam(value = "difficultyMax", required = false) Integer difficultyMax,
                       @RequestParam(value = "knowledge", required = false) String knowledge,
                       @RequestParam(value = "keyword", required = false) String keyword,
                       HttpServletResponse response) throws IOException {
        LoginUser user = WebUtil.requireUser();
        QuestionBankFile file = questionExportService.buildExport(user.getUserId(), user.getRealName(),
                typeId, questionId, difficultyMin, difficultyMax, knowledge, keyword);

        String json = questionExportService.toJson(file);
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);

        String filename = "question-bank-" + LocalDateTime.now().format(EXPORT_FILE_TIME) + ".json";
        response.setContentType("application/json; charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        response.setContentLength(bytes.length);
        response.getOutputStream().write(bytes);
        response.getOutputStream().flush();
    }
}

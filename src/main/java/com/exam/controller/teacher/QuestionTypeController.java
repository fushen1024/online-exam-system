package com.exam.controller.teacher;

import com.exam.common.ApiResponse;
import com.exam.common.LoginUser;
import com.exam.common.WebUtil;
import com.exam.dto.question.QuestionTypeSaveRequest;
import com.exam.dto.question.QuestionTypeVO;
import com.exam.service.questiontype.QuestionTypeService;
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
 * 教师端：题型管理（F-38、F-39）。
 * <p>
 * 所有查询与变更均带 {@code teacher_id} 条件。
 * <p>
 * 显式指定 bean 名，避免与其他模块同名 Controller 冲突。
 */
@Controller("teacherQuestionTypeController")
@RequestMapping("/teacher/question-type")
public class QuestionTypeController {

    private final QuestionTypeService questionTypeService;

    @Autowired
    public QuestionTypeController(QuestionTypeService questionTypeService) {
        this.questionTypeService = questionTypeService;
    }

    // ================= 页面 =================

    /** 题型列表页 */
    @GetMapping("/list")
    public String list(Model model) {
        LoginUser user = WebUtil.requireUser();
        model.addAttribute("pageTitle", "题型管理");
        model.addAttribute("types", questionTypeService.listTypes(user.getUserId()));
        return "teacher/question-type";
    }

    // ================= JSON =================

    /** 题型列表 JSON（含各题型题目数） */
    @GetMapping("/page")
    @ResponseBody
    public ApiResponse<List<QuestionTypeVO>> page() {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok(questionTypeService.listTypes(user.getUserId()));
    }

    // ================= 操作 =================

    /** 新增自定义题型（answerForm 必填，创建后不可修改） */
    @PostMapping("/create")
    @ResponseBody
    public ApiResponse<QuestionTypeVO> create(QuestionTypeSaveRequest request) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok("题型创建成功",
                questionTypeService.createType(user.getUserId(), request));
    }

    /** 编辑题型（内置题型仅可改排序） */
    @PostMapping("/update")
    @ResponseBody
    public ApiResponse<QuestionTypeVO> update(QuestionTypeSaveRequest request) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok("题型信息已保存",
                questionTypeService.updateType(user.getUserId(), request));
    }

    /** 启用 / 停用自定义题型（内置题型不可停用） */
    @PostMapping("/toggle")
    @ResponseBody
    public ApiResponse<QuestionTypeVO> toggle(@RequestParam("id") Long id,
                                              @RequestParam("enabled") Boolean enabled) {
        LoginUser user = WebUtil.requireUser();
        boolean enable = Boolean.TRUE.equals(enabled);
        return ApiResponse.ok(enable ? "题型已启用" : "题型已停用",
                questionTypeService.toggleType(user.getUserId(), id, enable));
    }
}

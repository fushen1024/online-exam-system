package com.exam.controller.teacher;

import com.exam.common.ApiResponse;
import com.exam.common.LoginUser;
import com.exam.common.WebUtil;
import com.exam.dto.rule.RuleBankStatVO;
import com.exam.dto.rule.RuleSaveRequest;
import com.exam.dto.rule.RuleValidateResult;
import com.exam.dto.rule.RuleVO;
import com.exam.service.rule.PaperRuleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 教师端：组卷规则管理（F-50 ~ F-54、F-40）。
 * <p>
 * 所有查询与变更均带 {@code teacher_id} 条件。
 * <p>
 * 显式指定 bean 名，避免与其他模块同名 Controller 冲突。
 */
@Controller("teacherRuleController")
@RequestMapping("/teacher/rule")
public class RuleController {

    private final PaperRuleService paperRuleService;

    @Autowired
    public RuleController(PaperRuleService paperRuleService) {
        this.paperRuleService = paperRuleService;
    }

    // ================= 页面 =================

    /** 规则列表页 */
    @GetMapping("/list")
    public String list(Model model) {
        LoginUser user = WebUtil.requireUser();
        model.addAttribute("pageTitle", "组卷规则");
        model.addAttribute("rules", paperRuleService.listRules(user.getUserId()));
        return "teacher/rule-list";
    }

    /** 新增 / 编辑规则页 */
    @GetMapping("/edit")
    public String edit(@RequestParam(value = "id", required = false) Long id, Model model) {
        LoginUser user = WebUtil.requireUser();
        if (id != null) {
            // 校验归属，避免跨教师越权
            paperRuleService.requireOwnedRule(user.getUserId(), id);
        }
        model.addAttribute("pageTitle", id == null ? "新增组卷规则" : "编辑组卷规则");
        model.addAttribute("ruleId", id);
        return "teacher/rule-edit";
    }

    // ================= 查询 JSON =================

    /** 规则详情（含明细与各明细当前可用题量） */
    @GetMapping("/detail")
    @ResponseBody
    public ApiResponse<RuleVO> detail(@RequestParam("id") Long id) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok(paperRuleService.getDetail(user.getUserId(), id));
    }

    /** 题库各题型可用题量（组卷界面实时显示，F-40） */
    @GetMapping("/bank-stat")
    @ResponseBody
    public ApiResponse<RuleBankStatVO> bankStat() {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok(paperRuleService.statBank(user.getUserId()));
    }

    // ================= 变更 =================

    /**
     * 新增 / 编辑规则（含明细）。
     * <p>
     * 保存前依次全部校验，任一失败整体拒绝，返回 code=409，data 含全部问题项。
     */
    @PostMapping("/save")
    @ResponseBody
    public ApiResponse<RuleVO> save(@RequestBody RuleSaveRequest request) {
        LoginUser user = WebUtil.requireUser();
        boolean create = request == null || request.getId() == null;
        RuleVO saved = paperRuleService.saveRule(user.getUserId(), request);
        return ApiResponse.ok(create ? "规则创建成功" : "规则已保存", saved);
    }

    /** 复制规则（含明细） */
    @PostMapping("/copy")
    @ResponseBody
    public ApiResponse<RuleVO> copy(@RequestParam("id") Long id) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok("规则已复制", paperRuleService.copyRule(user.getUserId(), id));
    }

    /** 删除规则（已被考试引用的规则不可删除，返回 409） */
    @PostMapping("/delete")
    @ResponseBody
    public ApiResponse<Void> delete(@RequestParam("id") Long id) {
        LoginUser user = WebUtil.requireUser();
        paperRuleService.deleteRule(user.getUserId(), id);
        return ApiResponse.ok("规则已删除", null);
    }

    /** 保存前预检：返回全部问题项（不抛异常） */
    @PostMapping("/validate")
    @ResponseBody
    public ApiResponse<RuleValidateResult> validate(@RequestBody RuleSaveRequest request) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok(paperRuleService.validate(user.getUserId(), request));
    }
}

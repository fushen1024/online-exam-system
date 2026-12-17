package com.exam.service.rule;

import com.exam.dto.rule.RuleBankStatVO;
import com.exam.dto.rule.RuleSaveRequest;
import com.exam.dto.rule.RuleValidateResult;
import com.exam.dto.rule.RuleVO;
import com.exam.entity.PaperRule;
import com.exam.entity.PaperRuleItem;

import java.util.List;

/**
 * 组卷规则服务（F-50 ~ F-54）。
 * <p>
 * 教师端所有方法必须带 {@code teacherId} 条件。
 */
public interface PaperRuleService {

    /** 规则列表（含明细与引用考试数） */
    List<RuleVO> listRules(Long teacherId);

    /** 规则详情（含明细与各明细当前可用题量） */
    RuleVO getDetail(Long teacherId, Long ruleId);

    /**
     * 新增 / 编辑规则（含明细），单事务。
     * <p>
     * 保存前依次全部校验，任一失败整体拒绝并抛出 409，data 含全部问题项。
     */
    RuleVO saveRule(Long teacherId, RuleSaveRequest request);

    /** 复制规则（含明细），返回新规则 */
    RuleVO copyRule(Long teacherId, Long ruleId);

    /** 删除规则；已被考试引用的规则不可删除（409） */
    void deleteRule(Long teacherId, Long ruleId);

    /** 保存前预检：返回全部问题项，不抛异常 */
    RuleValidateResult validate(Long teacherId, RuleSaveRequest request);

    /** 题库各题型可用题量统计（组卷界面实时显示，F-40） */
    RuleBankStatVO statBank(Long teacherId);

    /** 内部：取本人规则，不存在或越权抛 404 */
    PaperRule requireOwnedRule(Long teacherId, Long ruleId);

    /** 内部：规则明细（按 sortOrder 升序，含题型名与答案形态），供组卷算法使用 */
    List<PaperRuleItem> listItems(Long ruleId);
}

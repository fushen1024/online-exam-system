package com.exam.service.llm;

import com.exam.dto.llm.LlmBatchResult;
import com.exam.dto.llm.LlmOneResult;

import java.util.List;

/**
 * 大模型批改服务（docs/07 第 6 章）。
 * <p>
 * 未配置或 {@code enabled = 0} 时直接返回 400「未配置大模型服务」，不发起任何外部请求。
 */
public interface LlmGradeService {

    /** 大模型服务是否可用（用于页面置灰批改按钮） */
    boolean isAvailable();

    /**
     * 批量批改主观题：每题独立事务，单题失败不影响其他题目。
     *
     * @param teacherId 当前教师（必须为考试组织教师）
     * @param examId    考试 ID（必填）
     * @param paperIds  指定试卷；为空则全班
     */
    LlmBatchResult gradeBatch(Long teacherId, Long examId, List<Long> paperIds);

    /**
     * 单题重新批改（仅 {@code teacher_reviewed = 0} 时允许）。
     *
     * @throws com.exam.common.BizException 已复核 / 未配置 / 批改失败时抛出
     */
    LlmOneResult gradeOne(Long teacherId, Long paperQuestionId);
}

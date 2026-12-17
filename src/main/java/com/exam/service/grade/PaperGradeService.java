package com.exam.service.grade;

import java.math.BigDecimal;

/**
 * 交卷判分服务（共享契约接口）。
 * <p>
 * 实现由 M5 模块提供（{@code com.exam.service.grade.impl.PaperGradeServiceImpl}），
 * 由 M4 的 {@link com.exam.service.paper.PaperSubmitService} 在交卷事务中调用。
 * 接口签名禁止修改。
 */
public interface PaperGradeService {

    /**
     * 交卷后判分：客观题自动判分（写 is_correct / got_score）并汇总写 {@code exam_grade}。
     * <p>
     * 判分规则见 docs/04 6.4：
     * <ul>
     *   <li>SINGLE / JUDGE：answer_choice == answer_snapshot → 满分，否则 0</li>
     *   <li>MULTI：排序后字符串完全相等 → 满分，否则 0</li>
     *   <li>TEXT：不判分，got_score 保持 NULL，等待大模型批改或教师批改</li>
     * </ul>
     * 比较前两端都做 trim + 大写规范化，多选拆分排序重拼。
     *
     * @param paperId 试卷 ID
     * @return 客观题总得分
     */
    BigDecimal gradeOnSubmit(Long paperId);
}

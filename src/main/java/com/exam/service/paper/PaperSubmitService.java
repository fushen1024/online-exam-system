package com.exam.service.paper;

import com.exam.entity.ExamPaper;

/**
 * 统一交卷服务（共享契约接口）。
 * <p>
 * 实现由 M4 模块提供（{@code com.exam.service.studentexam.impl.PaperSubmitServiceImpl}）。
 * <b>主动交卷 / 超时 / 切屏超限 / 教师强制四条路径必须共用此方法</b>，
 * 靠 {@code UPDATE ... WHERE id=? AND status='IN_PROGRESS'} 保证只有一方生效。
 * <p>
 * 交卷内部需调用 {@link com.exam.service.grade.PaperGradeService#gradeOnSubmit(Long)} 完成客观题判分。
 */
public interface PaperSubmitService {

    /**
     * 提交试卷（幂等）。
     * <ul>
     *   <li>状态条件更新影响行数为 1 → 本次生效，执行客观题判分并写成绩</li>
     *   <li>影响行数为 0 → 已被其他路径提交，直接返回已有结果</li>
     * </ul>
     *
     * @param paperId    试卷 ID
     * @param submitType 交卷类型，取 {@code com.exam.common.PaperStatus} 的
     *                   {@code SUBMIT_MANUAL / SUBMIT_TIMEOUT / SUBMIT_SWITCH_LIMIT / SUBMIT_TEACHER_FORCE}
     * @return 交卷后的试卷实例（已含 submittedAt、submitType、status）
     */
    ExamPaper submit(Long paperId, String submitType);
}

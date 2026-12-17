package com.exam.service.paper;

import com.exam.entity.ExamPaper;
import com.exam.entity.ExamPaperQuestion;

import java.util.List;

/**
 * 随机组卷服务（共享契约接口）。
 * <p>
 * 实现由 M3 模块提供（{@code com.exam.service.paper.impl.PaperGenerateServiceImpl}），
 * M4 学生端调用。接口签名禁止修改。
 * <p>
 * 组卷算法见 docs/04 第 2 章：分层随机抽样 + Fisher-Yates 洗牌 + 立即写快照。
 */
public interface PaperGenerateService {

    /**
     * 为指定学生生成试卷实例（抽题 + 写快照），单事务。
     * <p>
     * 若该学生在该考试下已存在试卷实例（{@code (exam_id, student_id)} 唯一约束），
     * **必须直接返回已有实例，不得重新抽题**。
     *
     * @param examId    考试 ID
     * @param studentId 学生 ID
     * @return 试卷实例（含 paperNo、deadlineAt 等），已写入数据库
     * @throws com.exam.common.BizException 题量不足时抛 409；考试状态不允许时抛 409
     */
    ExamPaper generateForStudent(Long examId, Long studentId);

    /**
     * 抽样生成样卷供教师预览（**不写库**，不消耗任何状态）。
     *
     * @param ruleId    组卷规则 ID
     * @param teacherId 教师 ID（用于校验规则归属与题库范围）
     * @return 快照题目列表（已按 sortOrder 排序，字段取值与正式组卷一致）
     */
    List<ExamPaperQuestion> previewByRule(Long ruleId, Long teacherId);

    /**
     * 查询学生在该考试下的试卷实例，不存在返回 null。
     */
    ExamPaper getExistingPaper(Long examId, Long studentId);
}

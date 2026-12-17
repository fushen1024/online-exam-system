package com.exam.service.grade.impl;

import com.exam.common.AnswerForm;
import com.exam.common.BizException;
import com.exam.entity.ExamPaperQuestion;
import com.exam.mapper.ExamPaperQuestionMapper;
import com.exam.service.grade.GradeAggregator;
import com.exam.service.grade.PaperGradeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 交卷判分实现（docs/04 6.4）。
 * <p>
 * 由 M4 的交卷服务在<b>同一事务</b>中调用（传播行为 REQUIRED，加入外层事务）。
 * <ul>
 *   <li>SINGLE / JUDGE：规范化后相等 → 满分，否则 0</li>
 *   <li>MULTI：拆分排序重拼后完全相等 → 满分，否则 0</li>
 *   <li>TEXT：不判分，got_score 保持 NULL</li>
 * </ul>
 * 比较前两端统一走 {@link AnswerForm#normalizeAnswer}（trim + 大写，多选排序去重）。
 */
@Service
public class PaperGradeServiceImpl implements PaperGradeService {

    private static final Logger log = LoggerFactory.getLogger(PaperGradeServiceImpl.class);

    private final ExamPaperQuestionMapper examPaperQuestionMapper;
    private final GradeAggregator gradeAggregator;

    @Autowired
    public PaperGradeServiceImpl(ExamPaperQuestionMapper examPaperQuestionMapper,
                                 GradeAggregator gradeAggregator) {
        this.examPaperQuestionMapper = examPaperQuestionMapper;
        this.gradeAggregator = gradeAggregator;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal gradeOnSubmit(Long paperId) {
        if (paperId == null) {
            throw BizException.badRequest("试卷 ID 不能为空");
        }
        List<ExamPaperQuestion> questions = examPaperQuestionMapper.selectByPaperId(paperId);
        if (questions == null || questions.isEmpty()) {
            log.warn("试卷无题目，跳过客观题判分 paperId={}", paperId);
            gradeAggregator.recalc(paperId);
            return BigDecimal.ZERO;
        }

        LocalDateTime now = LocalDateTime.now();
        BigDecimal objectiveScore = BigDecimal.ZERO;
        int objectiveCount = 0;

        for (ExamPaperQuestion q : questions) {
            String form = q.getAnswerForm();
            if (!AnswerForm.isObjective(form)) {
                // TEXT：保持 got_score 为 NULL，等待大模型批改或教师批改
                continue;
            }
            objectiveCount++;
            String standard = AnswerForm.normalizeAnswer(form, q.getAnswerSnapshot());
            String answer = AnswerForm.normalizeAnswer(form, q.getAnswerChoice());
            boolean correct = standard != null && standard.equals(answer);
            BigDecimal got = correct
                    ? (q.getScore() == null ? BigDecimal.ZERO : q.getScore())
                    : BigDecimal.ZERO;

            examPaperQuestionMapper.updateObjectiveGrade(q.getId(), correct ? 1 : 0, got, now);
            objectiveScore = objectiveScore.add(got);
        }

        // 汇总写 exam_grade（幂等）
        gradeAggregator.recalc(paperId);

        log.info("客观题判分完成 paperId={} 客观题数={} 客观分={}", paperId, objectiveCount, objectiveScore);
        return objectiveScore;
    }
}

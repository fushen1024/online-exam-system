package com.exam.service.llm;

import com.exam.common.AnswerForm;
import com.exam.common.BizException;
import com.exam.entity.ExamPaperQuestion;
import com.exam.mapper.ExamGradeMapper;
import com.exam.mapper.ExamPaperMapper;
import com.exam.mapper.ExamPaperQuestionMapper;
import com.exam.service.grade.GradeAggregator;
import com.exam.service.grade.LlmStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 批改结果写库（<b>独立事务</b>，单题失败不影响其他题目）。
 * <p>
 * 写入顺序：
 * <ol>
 *   <li>{@code updateAiResult}：写 ai_score / ai_comment（模型建议，永不被教师复核覆盖）</li>
 *   <li>{@code updateGotScoreIfNotReviewed}：仅在 teacher_reviewed = 0 时同步最终分</li>
 *   <li>重新汇总 exam_grade</li>
 * </ol>
 */
@Service
public class LlmGradeWriter {

    private final ExamPaperMapper examPaperMapper;
    private final ExamGradeMapper examGradeMapper;
    private final ExamPaperQuestionMapper examPaperQuestionMapper;
    private final GradeAggregator gradeAggregator;

    @Autowired
    public LlmGradeWriter(ExamPaperMapper examPaperMapper,
                          ExamGradeMapper examGradeMapper,
                          ExamPaperQuestionMapper examPaperQuestionMapper,
                          GradeAggregator gradeAggregator) {
        this.examPaperMapper = examPaperMapper;
        this.examGradeMapper = examGradeMapper;
        this.examPaperQuestionMapper = examPaperQuestionMapper;
        this.gradeAggregator = gradeAggregator;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void saveResult(Long paperQuestionId, Long paperId, BigDecimal aiScore, String aiComment) {
        if (examPaperMapper.selectByIdForUpdate(paperId) == null) {
            throw BizException.notFound("试卷不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        examPaperQuestionMapper.updateAiResult(paperQuestionId, aiScore, aiComment, now);
        examPaperQuestionMapper.updateGotScoreIfNotReviewed(paperQuestionId, aiScore, now);
        gradeAggregator.recalc(paperId);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void markFailedIfUngraded(Long paperQuestionId, Long paperId) {
        if (examPaperMapper.selectByIdForUpdate(paperId) == null) {
            return;
        }
        ExamPaperQuestion question = examPaperQuestionMapper.selectById(paperQuestionId);
        if (question != null && paperId.equals(question.getPaperId())
                && AnswerForm.TEXT.equals(question.getAnswerForm())
                && question.getGotScore() == null && !Integer.valueOf(1).equals(question.getTeacherReviewed())) {
            examGradeMapper.updateLlmStatus(paperId, LlmStatus.PARTIAL_FAILED);
        }
    }
}

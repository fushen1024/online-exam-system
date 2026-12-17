package com.exam.service.grade;

import com.exam.common.AnswerForm;
import com.exam.common.BizException;
import com.exam.entity.ExamGrade;
import com.exam.entity.ExamPaper;
import com.exam.entity.ExamPaperQuestion;
import com.exam.mapper.ExamGradeMapper;
import com.exam.mapper.ExamPaperMapper;
import com.exam.mapper.ExamPaperQuestionMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 成绩汇总器：把逐题得分汇总写 {@code exam_grade}。
 * <p>
 * 交卷判分、教师复核、撤销复核、大模型批改后都调用 {@link #recalc}，
 * 写入用 {@code INSERT ... ON DUPLICATE KEY UPDATE}（唯一键 {@code uk_paper}）保证幂等。
 * <p>
 * 汇总口径（docs/04 6.5）：
 * <ul>
 *   <li>客观分 = Σ got_score（answer_form ∈ SINGLE/MULTI/JUDGE）</li>
 *   <li>主观分 = Σ got_score WHERE answer_form='TEXT' AND got_score IS NOT NULL</li>
 *   <li>未批改的主观题 got_score 为 NULL，不计入总分</li>
 * </ul>
 */
@Service
public class GradeAggregator {

    private final ExamPaperMapper examPaperMapper;
    private final ExamPaperQuestionMapper examPaperQuestionMapper;
    private final ExamGradeMapper examGradeMapper;

    @Autowired
    public GradeAggregator(ExamPaperMapper examPaperMapper,
                           ExamPaperQuestionMapper examPaperQuestionMapper,
                           ExamGradeMapper examGradeMapper) {
        this.examPaperMapper = examPaperMapper;
        this.examPaperQuestionMapper = examPaperQuestionMapper;
        this.examGradeMapper = examGradeMapper;
    }

    /**
     * 重新汇总某份试卷的成绩并落库。
     *
     * @param paperId 试卷 ID
     * @return 汇总后的成绩
     */
    @Transactional(rollbackFor = Exception.class)
    public ExamGrade recalc(Long paperId) {
        if (paperId == null) {
            throw BizException.badRequest("试卷 ID 不能为空");
        }
        ExamPaper paper = examPaperMapper.selectById(paperId);
        if (paper == null) {
            throw BizException.notFound("试卷不存在");
        }
        List<ExamPaperQuestion> questions = examPaperQuestionMapper.selectByPaperId(paperId);

        BigDecimal objective = BigDecimal.ZERO;
        BigDecimal subjective = BigDecimal.ZERO;
        BigDecimal full = BigDecimal.ZERO;
        int textCount = 0;
        int ungradedText = 0;
        int reviewedText = 0;

        for (ExamPaperQuestion q : questions) {
            BigDecimal score = q.getScore() == null ? BigDecimal.ZERO : q.getScore();
            full = full.add(score);
            if (AnswerForm.TEXT.equals(q.getAnswerForm())) {
                textCount++;
                if (q.getGotScore() == null) {
                    ungradedText++;
                } else {
                    subjective = subjective.add(q.getGotScore());
                }
                if (q.getTeacherReviewed() != null && q.getTeacherReviewed() == 1) {
                    reviewedText++;
                }
            } else if (q.getGotScore() != null) {
                objective = objective.add(q.getGotScore());
            }
        }

        ExamGrade existing = examGradeMapper.selectByPaperId(paperId);
        String llmStatus;
        if (textCount == 0) {
            llmStatus = LlmStatus.NONE;
        } else if (ungradedText == 0) {
            llmStatus = LlmStatus.DONE;
        } else if (existing != null && LlmStatus.PARTIAL_FAILED.equals(existing.getLlmStatus())) {
            // 已有失败标记时保留「待人工批改」，避免复核其他题目时被覆盖
            llmStatus = LlmStatus.PARTIAL_FAILED;
        } else {
            llmStatus = LlmStatus.PENDING;
        }

        int teacherReviewed = (textCount > 0 && reviewedText == textCount) ? 1 : 0;

        ExamGrade grade = new ExamGrade();
        grade.setPaperId(paperId);
        grade.setExamId(paper.getExamId());
        grade.setStudentId(paper.getStudentId());
        grade.setObjectiveScore(objective);
        grade.setSubjectiveScore(subjective);
        grade.setTotalScore(objective.add(subjective));
        grade.setFullScore(full);
        grade.setLlmStatus(llmStatus);
        grade.setTeacherReviewed(teacherReviewed);
        grade.setReviewedAt(teacherReviewed == 1 ? LocalDateTime.now() : null);
        examGradeMapper.upsert(grade);
        return grade;
    }
}

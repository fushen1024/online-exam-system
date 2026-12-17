package com.exam.service.grade.impl;

import com.exam.common.AnswerForm;
import com.exam.common.BizException;
import com.exam.common.Constants;
import com.exam.common.ErrorCode;
import com.exam.common.MsgType;
import com.exam.common.PaperStatus;
import com.exam.dto.grade.GradeQuestionVO;
import com.exam.dto.grade.GradeRowVO;
import com.exam.dto.grade.GradeStatVO;
import com.exam.dto.grade.PaperGradeDetailVO;
import com.exam.dto.grade.PublishResult;
import com.exam.dto.grade.QuestionAccuracyVO;
import com.exam.dto.grade.ReviewRequest;
import com.exam.dto.grade.StudentGradeVO;
import com.exam.dto.grade.WrongRankVO;
import com.exam.entity.Exam;
import com.exam.entity.ExamGrade;
import com.exam.entity.ExamPaper;
import com.exam.entity.ExamPaperQuestion;
import com.exam.mapper.ClassQueryMapper;
import com.exam.mapper.ExamGradeMapper;
import com.exam.mapper.ExamMapper;
import com.exam.mapper.ExamPaperMapper;
import com.exam.mapper.ExamPaperQuestionMapper;
import com.exam.service.grade.GradeAggregator;
import com.exam.service.grade.GradeService;
import com.exam.service.grade.LlmStatus;
import com.exam.service.message.MessageService;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 批改与成绩服务实现。
 */
@Service
public class GradeServiceImpl implements GradeService {

    private static final Logger log = LoggerFactory.getLogger(GradeServiceImpl.class);

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    /** 错题榜条数 */
    private static final int WRONG_RANK_LIMIT = 10;
    /** 及格线系数 */
    private static final BigDecimal PASS_RATIO = new BigDecimal("0.6");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final ExamMapper examMapper;
    private final ExamPaperMapper examPaperMapper;
    private final ExamPaperQuestionMapper examPaperQuestionMapper;
    private final ExamGradeMapper examGradeMapper;
    private final ClassQueryMapper classQueryMapper;
    private final GradeAggregator gradeAggregator;
    private final MessageService messageService;

    @Autowired
    public GradeServiceImpl(ExamMapper examMapper,
                            ExamPaperMapper examPaperMapper,
                            ExamPaperQuestionMapper examPaperQuestionMapper,
                            ExamGradeMapper examGradeMapper,
                            ClassQueryMapper classQueryMapper,
                            GradeAggregator gradeAggregator,
                            MessageService messageService) {
        this.examMapper = examMapper;
        this.examPaperMapper = examPaperMapper;
        this.examPaperQuestionMapper = examPaperQuestionMapper;
        this.examGradeMapper = examGradeMapper;
        this.classQueryMapper = classQueryMapper;
        this.gradeAggregator = gradeAggregator;
        this.messageService = messageService;
    }

    // ================= 教师端：列表与详情 =================

    @Override
    public List<GradeRowVO> listGrades(Long teacherId, Long examId) {
        requireOwnedExam(teacherId, examId);
        List<GradeRowVO> rows = examGradeMapper.selectRowsByExamId(examId);
        return rows == null ? new ArrayList<>() : rows;
    }

    @Override
    public PaperGradeDetailVO getPaperDetail(Long teacherId, Long paperId) {
        if (paperId == null) {
            throw BizException.badRequest("试卷 ID 不能为空");
        }
        ExamPaper paper = examPaperMapper.selectById(paperId);
        if (paper == null) {
            throw BizException.notFound("试卷不存在");
        }
        Exam exam = requireOwnedExam(teacherId, paper.getExamId());
        return buildDetail(paper, exam, false);
    }

    // ================= 教师端：复核 =================

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void review(Long teacherId, ReviewRequest request) {
        if (request == null || request.getPaperQuestionId() == null) {
            throw BizException.badRequest("题目 ID 不能为空");
        }
        ExamPaperQuestion question = examPaperQuestionMapper.selectById(request.getPaperQuestionId());
        if (question == null) {
            throw BizException.notFound("题目不存在");
        }
        ExamPaper paper = examPaperMapper.selectById(question.getPaperId());
        if (paper == null) {
            throw BizException.notFound("试卷不存在");
        }
        requireOwnedExam(teacherId, paper.getExamId());

        BigDecimal gotScore = request.getGotScore();
        if (gotScore == null) {
            throw BizException.badRequest("请填写最终得分");
        }
        BigDecimal full = question.getScore() == null ? BigDecimal.ZERO : question.getScore();
        if (gotScore.compareTo(BigDecimal.ZERO) < 0 || gotScore.compareTo(full) > 0) {
            throw BizException.badRequest("得分必须在 0 ~ " + full.toPlainString() + " 之间");
        }

        String comment = request.getComment() == null ? null : request.getComment().trim();
        if (comment != null && comment.length() > Constants.LLM_COMMENT_MAX_CHARS) {
            throw BizException.badRequest("评语不能超过 " + Constants.LLM_COMMENT_MAX_CHARS + " 个字符");
        }
        if (comment != null && comment.isEmpty()) {
            comment = null;
        }

        // 只写 got_score / teacher_comment / teacher_reviewed，ai_score 与 ai_comment 永不被覆盖
        lockPaperForGrading(paper.getId());
        examPaperQuestionMapper.updateTeacherReview(question.getId(), gotScore, comment, 1);
        gradeAggregator.recalc(paper.getId());

        log.info("教师复核完成 paperQuestionId={} gotScore={} teacherId={}",
                question.getId(), gotScore, teacherId);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void cancelReview(Long teacherId, Long paperQuestionId) {
        if (paperQuestionId == null) {
            throw BizException.badRequest("题目 ID 不能为空");
        }
        ExamPaperQuestion question = examPaperQuestionMapper.selectById(paperQuestionId);
        if (question == null) {
            throw BizException.notFound("题目不存在");
        }
        ExamPaper paper = examPaperMapper.selectById(question.getPaperId());
        if (paper == null) {
            throw BizException.notFound("试卷不存在");
        }
        requireOwnedExam(teacherId, paper.getExamId());

        lockPaperForGrading(paper.getId());
        examPaperQuestionMapper.cancelTeacherReview(paperQuestionId);
        gradeAggregator.recalc(paper.getId());

        log.info("教师撤销复核 paperQuestionId={} teacherId={}", paperQuestionId, teacherId);
    }

    // ================= 教师端：统计 =================

    @Override
    public GradeStatVO stat(Long teacherId, Long examId) {
        Exam exam = requireOwnedExam(teacherId, examId);

        GradeStatVO vo = new GradeStatVO();
        vo.setExamId(exam.getId());
        vo.setExamTitle(exam.getTitle());

        Map<String, Object> stat = examGradeMapper.selectScoreStat(examId);
        int paperCount = toInt(stat == null ? null : stat.get("paperCount"));
        int passCount = toInt(stat == null ? null : stat.get("passCount"));
        BigDecimal fullScore = toBigDecimal(stat == null ? null : stat.get("fullScore"));

        vo.setPaperCount(paperCount);
        vo.setPassCount(passCount);
        vo.setFullScore(fullScore);
        vo.setAvgScore(scale1(toBigDecimal(stat == null ? null : stat.get("avgScore"))));
        vo.setMaxScore(toBigDecimal(stat == null ? null : stat.get("maxScore")));
        vo.setMinScore(toBigDecimal(stat == null ? null : stat.get("minScore")));
        vo.setPassLine(fullScore.multiply(PASS_RATIO).setScale(1, RoundingMode.HALF_UP));
        vo.setPassRate(paperCount <= 0
                ? BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP)
                : BigDecimal.valueOf(passCount)
                        .multiply(HUNDRED)
                        .divide(BigDecimal.valueOf(paperCount), 1, RoundingMode.HALF_UP));

        List<Map<String, Object>> accuracyRows = examPaperQuestionMapper.selectQuestionAccuracy(examId);
        if (accuracyRows != null) {
            for (Map<String, Object> row : accuracyRows) {
                QuestionAccuracyVO item = new QuestionAccuracyVO();
                item.setSortOrder(toInt(row.get("sortOrder")));
                item.setTypeName(row.get("typeName") == null ? null : String.valueOf(row.get("typeName")));
                item.setStem(row.get("stem") == null ? null : String.valueOf(row.get("stem")));
                item.setScore(toBigDecimal(row.get("score")));
                int total = toInt(row.get("totalCount"));
                int correct = toInt(row.get("correctCount"));
                item.setTotalCount(total);
                item.setCorrectCount(correct);
                item.setAccuracy(total <= 0
                        ? BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP)
                        : BigDecimal.valueOf(correct)
                                .multiply(HUNDRED)
                                .divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP));
                vo.getQuestionAccuracy().add(item);
            }
        }

        List<Map<String, Object>> wrongRows = examPaperQuestionMapper.selectWrongRank(examId, WRONG_RANK_LIMIT);
        if (wrongRows != null) {
            for (Map<String, Object> row : wrongRows) {
                WrongRankVO item = new WrongRankVO();
                Object questionId = row.get("questionId");
                item.setQuestionId(questionId == null ? null : Long.valueOf(String.valueOf(questionId)));
                item.setSortOrder(toInt(row.get("sortOrder")));
                item.setTypeName(row.get("typeName") == null ? null : String.valueOf(row.get("typeName")));
                item.setStem(row.get("stem") == null ? null : String.valueOf(row.get("stem")));
                item.setWrongCount(toInt(row.get("wrongCount")));
                vo.getWrongRank().add(item);
            }
        }
        return vo;
    }

    // ================= 教师端：发布与导出 =================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PublishResult publish(Long teacherId, Long examId) {
        Exam exam = requireOwnedExam(teacherId, examId);

        int submitted = examPaperMapper.countSubmittedByExam(examId);
        if (submitted <= 0) {
            throw BizException.conflict("暂无已交卷试卷，无法发布成绩");
        }

        boolean republished = exam.gradePublishedFlag();
        examMapper.updateGradePublished(examId);

        List<Long> studentIds = classQueryMapper.selectStudentIdsByClass(exam.getClassId());
        int notified = studentIds == null ? 0 : studentIds.size();

        String title = "成绩已发布：" + exam.getTitle();
        if (title.length() > 150) {
            title = title.substring(0, 150);
        }
        String content = "《" + exam.getTitle() + "》成绩已发布，请前往「我的成绩」查看总分、各题得分与解析。";
        if (content.length() > 1000) {
            content = content.substring(0, 1000);
        }
        messageService.sendToClass(teacherId, exam.getClassId(), MsgType.GRADE, title, content, examId);

        log.info("发布成绩 examId={} teacherId={} 已交卷={} 通知人数={} 重新发布={}",
                examId, teacherId, submitted, notified, republished);
        return PublishResult.of(examId, exam.getTitle(), notified, submitted, republished);
    }

    @Override
    public void exportExcel(Long teacherId, Long examId, OutputStream out) {
        Exam exam = requireOwnedExam(teacherId, examId);
        List<GradeRowVO> rows = listGrades(teacherId, examId);

        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("成绩");

            Row header = sheet.createRow(0);
            String[] titles = {"序号", "学号", "姓名", "客观分", "主观分", "总分", "满分",
                    "切屏次数", "交卷方式", "交卷时间", "批改状态"};
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            var headerStyle = workbook.createCellStyle();
            headerStyle.setFont(headerFont);
            for (int i = 0; i < titles.length; i++) {
                var cell = header.createCell(i);
                cell.setCellValue(titles[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, 4000);
            }

            int rowIndex = 1;
            for (GradeRowVO row : rows) {
                Row r = sheet.createRow(rowIndex++);
                r.createCell(0).setCellValue(rowIndex - 1);
                r.createCell(1).setCellValue(nullToEmpty(row.getStudentNo()));
                r.createCell(2).setCellValue(nullToEmpty(row.getRealName()));
                r.createCell(3).setCellValue(toDouble(row.getObjectiveScore()));
                r.createCell(4).setCellValue(toDouble(row.getSubjectiveScore()));
                r.createCell(5).setCellValue(toDouble(row.getTotalScore()));
                r.createCell(6).setCellValue(toDouble(row.getFullScore()));
                r.createCell(7).setCellValue(row.getSwitchCount() == null ? 0 : row.getSwitchCount());
                r.createCell(8).setCellValue(PaperStatus.submitTypeLabel(row.getSubmitType()));
                r.createCell(9).setCellValue(row.getSubmittedAt() == null ? "" : row.getSubmittedAt().format(DTF));
                r.createCell(10).setCellValue(LlmStatus.label(row.getLlmStatus()));
            }

            workbook.write(out);
            log.info("导出成绩 Excel examId={} 行数={}", exam.getId(), rows.size());
        } catch (Exception e) {
            throw new BizException(ErrorCode.SERVER_ERROR, "成绩导出失败：" + e.getMessage());
        }
    }

    // ================= 学生端 =================

    @Override
    public List<StudentGradeVO> listMyGrades(Long studentId) {
        List<ExamGrade> grades = examGradeMapper.selectPublishedByStudent(studentId);
        List<StudentGradeVO> list = new ArrayList<>();
        if (grades == null) {
            return list;
        }
        for (ExamGrade grade : grades) {
            StudentGradeVO vo = new StudentGradeVO();
            vo.setExamId(grade.getExamId());
            vo.setExamTitle(grade.getExamTitle());
            vo.setPaperId(grade.getPaperId());
            vo.setPaperNo(grade.getPaperNo());
            vo.setObjectiveScore(grade.getObjectiveScore());
            vo.setSubjectiveScore(grade.getSubjectiveScore());
            vo.setTotalScore(grade.getTotalScore());
            vo.setFullScore(grade.getFullScore());
            vo.setSubmittedAt(grade.getSubmittedAt());
            vo.setSubmitType(grade.getSubmitType());
            list.add(vo);
        }
        return list;
    }

    @Override
    public PaperGradeDetailVO getMyGradeDetail(Long studentId, Long examId) {
        if (examId == null) {
            throw BizException.badRequest("考试 ID 不能为空");
        }
        Exam exam = examMapper.selectById(examId);
        // 成绩未发布：学生不可见
        if (exam == null || !exam.gradePublishedFlag()) {
            return null;
        }
        ExamPaper paper = examPaperMapper.selectByExamAndStudent(examId, studentId);
        // 必须本人试卷且已交卷
        if (paper == null || !PaperStatus.isSubmitted(paper.getStatus())) {
            return null;
        }
        if (!studentId.equals(paper.getStudentId())) {
            return null;
        }
        return buildDetail(paper, exam, true);
    }

    // ================= 内部工具 =================

    /** 教师访问必须带 teacherId 条件 */
    private void lockPaperForGrading(Long paperId) {
        if (examPaperMapper.selectByIdForUpdate(paperId) == null) {
            throw BizException.notFound("试卷不存在");
        }
    }

    private Exam requireOwnedExam(Long teacherId, Long examId) {
        if (examId == null) {
            throw BizException.badRequest("考试 ID 不能为空");
        }
        Exam exam = examMapper.selectByIdAndTeacher(examId, teacherId);
        if (exam == null) {
            throw BizException.notFound("考试不存在或无权访问");
        }
        return exam;
    }

    /**
     * 组装答卷详情。
     *
     * @param forStudent 学生端调用时剥离评分标准（rubric）等教师向字段
     */
    private PaperGradeDetailVO buildDetail(ExamPaper paper, Exam exam, boolean forStudent) {
        ExamGrade grade = examGradeMapper.selectDetailByPaperId(paper.getId());
        List<ExamPaperQuestion> questions = examPaperQuestionMapper.selectByPaperId(paper.getId());

        PaperGradeDetailVO vo = new PaperGradeDetailVO();
        vo.setPaperId(paper.getId());
        vo.setExamId(exam.getId());
        vo.setStudentId(paper.getStudentId());
        vo.setPaperNo(paper.getPaperNo());
        vo.setExamTitle(exam.getTitle());
        vo.setPaperStatus(paper.getStatus());
        vo.setSubmitType(paper.getSubmitType());
        vo.setSubmittedAt(paper.getSubmittedAt());
        vo.setSwitchCount(paper.getSwitchCount());
        vo.setPublished(exam.gradePublishedFlag());

        if (grade != null) {
            vo.setStudentNo(grade.getStudentNo());
            vo.setRealName(grade.getRealName());
            vo.setObjectiveScore(grade.getObjectiveScore());
            vo.setSubjectiveScore(grade.getSubjectiveScore());
            vo.setTotalScore(grade.getTotalScore());
            vo.setFullScore(grade.getFullScore());
            vo.setLlmStatus(grade.getLlmStatus());
            vo.setTeacherReviewed(grade.getTeacherReviewed());
        }

        int ungraded = 0;
        if (questions != null) {
            for (ExamPaperQuestion q : questions) {
                GradeQuestionVO item = new GradeQuestionVO();
                item.setPaperQuestionId(q.getId());
                item.setSortOrder(q.getSortOrder());
                item.setTypeName(q.getTypeName());
                item.setAnswerForm(q.getAnswerForm());
                item.setStem(q.getStemSnapshot());
                item.setOptionsSnapshot(q.getOptionsSnapshot());
                item.setAnswerSnapshot(q.getAnswerSnapshot());
                item.setReferenceSnapshot(q.getReferenceSnapshot());
                item.setAnalysisSnapshot(q.getAnalysisSnapshot());
                // 评分标准仅教师可见
                item.setRubricSnapshot(forStudent ? null : q.getRubricSnapshot());
                item.setScore(q.getScore());
                item.setAnswerChoice(q.getAnswerChoice());
                item.setAnswerText(q.getAnswerText());
                item.setIsCorrect(q.getIsCorrect());
                item.setAiScore(q.getAiScore());
                item.setAiComment(q.getAiComment());
                item.setGotScore(q.getGotScore());
                item.setTeacherComment(forStudent ? null : q.getTeacherComment());
                item.setTeacherReviewed(q.getTeacherReviewed());
                if (AnswerForm.TEXT.equals(q.getAnswerForm()) && q.getGotScore() == null) {
                    ungraded++;
                }
                vo.getQuestions().add(item);
            }
        }
        vo.setUngradedCount(ungraded);
        return vo;
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    private static double toDouble(BigDecimal value) {
        return value == null ? 0D : value.doubleValue();
    }

    private static int toInt(Object value) {
        if (value == null) {
            return 0;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        try {
            return new BigDecimal(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private static BigDecimal scale1(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value.setScale(1, RoundingMode.HALF_UP);
    }
}

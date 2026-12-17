package com.exam.service.paper.impl;

import com.exam.common.BizException;
import com.exam.common.ExamStatus;
import com.exam.common.JacksonObjectMapperFactory;
import com.exam.common.PaperStatus;
import com.exam.dto.exam.OptionSnapshotDto;
import com.exam.entity.Exam;
import com.exam.entity.ExamPaper;
import com.exam.entity.ExamPaperQuestion;
import com.exam.entity.PaperRule;
import com.exam.entity.PaperRuleItem;
import com.exam.entity.Question;
import com.exam.entity.QuestionOption;
import com.exam.mapper.ExamMapper;
import com.exam.mapper.ExamPaperMapper;
import com.exam.mapper.ExamPaperQuestionMapper;
import com.exam.mapper.QuestionQueryMapper;
import com.exam.service.paper.PaperGenerateService;
import com.exam.service.rule.PaperRuleService;
import com.exam.service.rule.RuleValidator;
import com.exam.util.DateUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 随机组卷服务实现（docs/04 第 2 章）。
 * <p>
 * 算法要点：
 * <ul>
 *   <li>分层随机抽样：按 {@code paper_rule_item} 逐条处理，每条明细独立抽取</li>
 *   <li>随机源使用 {@link ThreadLocalRandom} + Fisher-Yates 洗牌，<b>禁用 SQL {@code ORDER BY RAND()}</b></li>
 *   <li>先只查候选 ID（覆盖索引），再按主键批量取详情</li>
 *   <li>抽题完成后<b>立即写快照</b>，学生端查询永不 join {@code question} 表</li>
 *   <li>同一学生重复进入复用已有实例，<b>不重新抽题</b></li>
 * </ul>
 */
@Service
public class PaperGenerateServiceImpl implements PaperGenerateService {

    private static final Logger log = LoggerFactory.getLogger(PaperGenerateServiceImpl.class);

    /** 试卷编号中 ID 的位数 */
    private static final int NO_PAD = 3;

    private final ExamMapper examMapper;
    private final ExamPaperMapper examPaperMapper;
    private final ExamPaperQuestionMapper examPaperQuestionMapper;
    private final QuestionQueryMapper questionQueryMapper;
    private final PaperRuleService paperRuleService;

    @Autowired
    public PaperGenerateServiceImpl(ExamMapper examMapper,
                                    ExamPaperMapper examPaperMapper,
                                    ExamPaperQuestionMapper examPaperQuestionMapper,
                                    QuestionQueryMapper questionQueryMapper,
                                    PaperRuleService paperRuleService) {
        this.examMapper = examMapper;
        this.examPaperMapper = examPaperMapper;
        this.examPaperQuestionMapper = examPaperQuestionMapper;
        this.questionQueryMapper = questionQueryMapper;
        this.paperRuleService = paperRuleService;
    }

    // ================= 正式组卷 =================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ExamPaper generateForStudent(Long examId, Long studentId) {
        if (examId == null || studentId == null) {
            throw BizException.badRequest("考试 ID 与学生 ID 不能为空");
        }

        // 1. 先查是否已存在实例：存在则直接返回，不重新抽题（B-06）
        ExamPaper existing = examPaperMapper.selectByExamAndStudent(examId, studentId);
        if (existing != null) {
            return existing;
        }

        Exam exam = examMapper.selectById(examId);
        if (exam == null) {
            throw BizException.notFound("考试不存在");
        }
        if (!ExamStatus.canEnter(exam.getStatus())) {
            throw BizException.conflict(ExamStatus.PUBLISHED.equals(exam.getStatus())
                    ? "考试尚未开始" : "考试已结束，无法进入");
        }
        if (exam.getEndTime() != null && !LocalDateTime.now().isBefore(exam.getEndTime())) {
            throw BizException.conflict("不在考试时间范围内");
        }

        // 规则必须属于组织教师
        PaperRule rule = paperRuleService.requireOwnedRule(exam.getTeacherId(), exam.getRuleId());
        List<PaperRuleItem> items = paperRuleService.listItems(rule.getId());
        if (items == null || items.isEmpty()) {
            throw BizException.conflict("组卷规则没有明细，无法生成试卷，请联系教师");
        }

        // 2~8. 抽题并构建快照（题型区块按 sortOrder，题型内顺序随机）
        List<ExamPaperQuestion> snapshots = drawQuestions(exam.getTeacherId(), items);

        // 9. 写 exam_paper：deadlineAt = min(now + durationMinutes, exam.endTime)
        LocalDateTime now = LocalDateTime.now();
        ExamPaper paper = new ExamPaper();
        paper.setExamId(examId);
        paper.setStudentId(studentId);
        paper.setPaperNo(buildPaperNo(now, examId, studentId));
        paper.setStatus(PaperStatus.IN_PROGRESS);
        paper.setStartedAt(now);
        paper.setDeadlineAt(calcDeadline(now, exam));
        paper.setSwitchCount(0);
        paper.setFullscreenExitCount(0);
        paper.setMultiTabCount(0);
        paper.setLocationBypass(0);
        paper.setRecordEnabled(exam.getNeedRecord() == null ? 1 : exam.getNeedRecord());
        paper.setCameraEnabled(exam.getNeedCamera() == null ? 1 : exam.getNeedCamera());
        paper.setLastActiveAt(now);

        try {
            examPaperMapper.insert(paper);
        } catch (DuplicateKeyException e) {
            // (exam_id, student_id) 唯一约束：并发下另一路径已生成，直接复用已有实例
            ExamPaper concurrent = examPaperMapper.selectByExamAndStudent(examId, studentId);
            if (concurrent != null) {
                return concurrent;
            }
            throw BizException.conflict("试卷正在生成中，请稍后重试");
        }

        // 7. 立即写快照
        for (ExamPaperQuestion snapshot : snapshots) {
            snapshot.setPaperId(paper.getId());
        }
        examPaperQuestionMapper.insertBatch(snapshots);

        log.info("生成试卷实例 paperId={} paperNo={} examId={} studentId={} 题目数={}",
                paper.getId(), paper.getPaperNo(), examId, studentId, snapshots.size());
        return paper;
    }

    // ================= 样卷预览 =================

    @Override
    public List<ExamPaperQuestion> previewByRule(Long ruleId, Long teacherId) {
        if (ruleId == null || teacherId == null) {
            throw BizException.badRequest("规则 ID 与教师 ID 不能为空");
        }
        PaperRule rule = paperRuleService.requireOwnedRule(teacherId, ruleId);
        List<PaperRuleItem> items = paperRuleService.listItems(rule.getId());
        if (items == null || items.isEmpty()) {
            throw BizException.conflict("组卷规则没有明细，无法生成样卷");
        }
        // 与正式组卷同一算法，但不写库、不消耗任何状态
        List<ExamPaperQuestion> snapshots = drawQuestions(teacherId, items);
        log.info("教师预览样卷 ruleId={} teacherId={} 题目数={}", ruleId, teacherId, snapshots.size());
        return snapshots;
    }

    @Override
    public ExamPaper getExistingPaper(Long examId, Long studentId) {
        if (examId == null || studentId == null) {
            return null;
        }
        return examPaperMapper.selectByExamAndStudent(examId, studentId);
    }

    // ================= 抽题核心 =================

    /**
     * 分层随机抽样并构建快照题目列表（不写库）。
     * <p>
     * 题型区块按明细 {@code sortOrder} 排列，题型内题目顺序随机。
     */
    private List<ExamPaperQuestion> drawQuestions(Long teacherId, List<PaperRuleItem> items) {
        Set<Long> usedTypes = new HashSet<>();
        for (PaperRuleItem item : items) {
            if (!usedTypes.add(item.getTypeId())) {
                throw BizException.conflict("组卷规则重复配置题型：" + safeTypeName(item) + "，请先修正规则");
            }
        }

        // 已抽中的题目 ID：保证同一试卷内不重复
        Set<Long> used = new HashSet<>();
        List<Long> selectedIds = new ArrayList<>();
        List<PaperRuleItem> owners = new ArrayList<>();

        for (PaperRuleItem item : items) {
            int required = item.getQuestionCount() == null ? 0 : item.getQuestionCount();
            if (required <= 0) {
                throw BizException.conflict("规则明细「" + safeTypeName(item) + "」的抽取数量必须大于 0");
            }

            // 3. 仅查候选 ID（覆盖索引）
            List<Long> candidates = questionQueryMapper.selectIdsByFilter(teacherId, item.getTypeId(),
                    item.getDifficultyMin(), item.getDifficultyMax(),
                    RuleValidator.splitKnowledge(item.getKnowledgeFilter()));
            List<Long> pool = new ArrayList<>(candidates == null ? 0 : candidates.size());
            if (candidates != null) {
                for (Long id : candidates) {
                    if (id != null && !used.contains(id)) {
                        pool.add(id);
                    }
                }
            }

            // 4. 校验题量
            if (pool.size() < required) {
                throw BizException.conflict(safeTypeName(item) + "需要 " + required
                        + " 题，题库当前可用 " + pool.size() + " 题");
            }

            // 5. Fisher-Yates 洗牌后取前 N 个（禁用 SQL ORDER BY RAND()）
            shuffle(pool);
            for (int i = 0; i < required; i++) {
                Long id = pool.get(i);
                used.add(id);
                selectedIds.add(id);
                owners.add(item);
            }
        }

        // 6. 批量取详情
        List<Question> questions = questionQueryMapper.selectByIds(selectedIds);
        if (questions == null || questions.size() != selectedIds.size()) {
            throw BizException.conflict("题库数据已变更，请重新生成试卷");
        }
        Map<Long, Question> questionMap = new HashMap<>(questions.size());
        for (Question q : questions) {
            questionMap.put(q.getId(), q);
        }

        List<QuestionOption> options = questionQueryMapper.selectOptionsByQuestionIds(selectedIds);
        Map<Long, List<QuestionOption>> optionMap = new HashMap<>();
        if (options != null) {
            for (QuestionOption option : options) {
                optionMap.computeIfAbsent(option.getQuestionId(), k -> new ArrayList<>()).add(option);
            }
        }

        // 7. 构建快照，sortOrder 从 1 连续编号
        List<ExamPaperQuestion> snapshots = new ArrayList<>(selectedIds.size());
        for (int i = 0; i < selectedIds.size(); i++) {
            Long questionId = selectedIds.get(i);
            PaperRuleItem item = owners.get(i);
            Question question = questionMap.get(questionId);
            if (question == null) {
                throw BizException.conflict("题库数据已变更，请重新生成试卷");
            }

            String typeName = question.getTypeName() != null ? question.getTypeName() : item.getTypeName();
            String answerForm = question.getAnswerForm() != null ? question.getAnswerForm() : item.getAnswerForm();
            if (typeName == null || answerForm == null) {
                throw BizException.conflict("题目 " + questionId + " 的题型已不存在，请联系教师补充题库");
            }

            ExamPaperQuestion snapshot = new ExamPaperQuestion();
            snapshot.setQuestionId(questionId);
            snapshot.setSortOrder(i + 1);
            snapshot.setTypeName(typeName);
            snapshot.setAnswerForm(answerForm);
            snapshot.setStemSnapshot(question.getStem());
            snapshot.setOptionsSnapshot(serializeOptions(optionMap.get(questionId)));
            snapshot.setAnswerSnapshot(question.getAnswer());
            snapshot.setReferenceSnapshot(question.getReferenceAnswer());
            snapshot.setRubricSnapshot(question.getRubric());
            snapshot.setAnalysisSnapshot(question.getAnalysis());
            // 分值取规则明细的 scorePerQuestion，不取题目 defaultScore
            snapshot.setScore(item.getScorePerQuestion());
            snapshot.setTeacherReviewed(0);
            snapshots.add(snapshot);
        }
        return snapshots;
    }

    /** Fisher-Yates 洗牌，随机源为 {@link ThreadLocalRandom} */
    private void shuffle(List<Long> list) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = list.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            Long tmp = list.get(i);
            list.set(i, list.get(j));
            list.set(j, tmp);
        }
    }

    /** 选项按 sortOrder 序列化为 JSON：[{label,content}]；无选项返回 null */
    private String serializeOptions(List<QuestionOption> options) {
        if (options == null || options.isEmpty()) {
            return null;
        }
        List<OptionSnapshotDto> list = new ArrayList<>(options.size());
        for (QuestionOption option : options) {
            list.add(new OptionSnapshotDto(option.getLabel(), option.getContent()));
        }
        try {
            return JacksonObjectMapperFactory.shared().writeValueAsString(list);
        } catch (JsonProcessingException e) {
            throw BizException.conflict("选项快照序列化失败：" + e.getOriginalMessage());
        }
    }

    /** 个人截止时间 = min(now + durationMinutes, exam.endTime) */
    private LocalDateTime calcDeadline(LocalDateTime now, Exam exam) {
        Integer duration = exam.getDurationMinutes();
        LocalDateTime personal = duration == null ? now : now.plusMinutes(duration);
        LocalDateTime endTime = exam.getEndTime();
        if (endTime != null && endTime.isBefore(personal)) {
            return endTime;
        }
        return personal;
    }

    /** 试卷编号：E{yyyyMMdd}{examId 三位}-S{studentId 三位}，如 E20261214001-S023 */
    private String buildPaperNo(LocalDateTime now, Long examId, Long studentId) {
        return DateUtil.examNoPrefix(now) + pad(examId) + "-S" + pad(studentId);
    }

    private String pad(Long value) {
        String text = String.valueOf(value == null ? 0L : value);
        StringBuilder sb = new StringBuilder();
        for (int i = text.length(); i < NO_PAD; i++) {
            sb.append('0');
        }
        return sb.append(text).toString();
    }

    private String safeTypeName(PaperRuleItem item) {
        return item.getTypeName() != null ? item.getTypeName() : "题型 " + item.getTypeId();
    }
}

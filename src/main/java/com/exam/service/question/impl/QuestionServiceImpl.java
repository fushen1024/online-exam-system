package com.exam.service.question.impl;

import com.exam.common.AnswerForm;
import com.exam.common.BizException;
import com.exam.common.PageResult;
import com.exam.dto.question.OptionItem;
import com.exam.dto.question.QuestionSaveRequest;
import com.exam.dto.question.QuestionStatVO;
import com.exam.dto.question.QuestionVO;
import com.exam.entity.Question;
import com.exam.entity.QuestionOption;
import com.exam.entity.QuestionType;
import com.exam.mapper.QuestionMapper;
import com.exam.mapper.QuestionOptionMapper;
import com.exam.mapper.QuestionQueryMapper;
import com.exam.service.question.QuestionDraft;
import com.exam.service.question.QuestionService;
import com.exam.service.question.QuestionValidator;
import com.exam.service.questiontype.QuestionTypeService;
import com.exam.util.HashUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 题库服务实现。
 */
@Service
public class QuestionServiceImpl implements QuestionService {

    private static final Logger log = LoggerFactory.getLogger(QuestionServiceImpl.class);

    /** 批量操作单次上限 */
    private static final int MAX_BATCH = 500;

    private final QuestionMapper questionMapper;
    private final QuestionOptionMapper questionOptionMapper;
    private final QuestionQueryMapper questionQueryMapper;
    private final QuestionTypeService questionTypeService;

    @Autowired
    public QuestionServiceImpl(QuestionMapper questionMapper,
                               QuestionOptionMapper questionOptionMapper,
                               QuestionQueryMapper questionQueryMapper,
                               QuestionTypeService questionTypeService) {
        this.questionMapper = questionMapper;
        this.questionOptionMapper = questionOptionMapper;
        this.questionQueryMapper = questionQueryMapper;
        this.questionTypeService = questionTypeService;
    }

    // ================= 查询 =================

    @Override
    public PageResult<QuestionVO> pageQuestions(Long teacherId, Long typeId, Integer difficultyMin,
                                                Integer difficultyMax, String knowledge, String keyword,
                                                Integer page, Integer size) {
        int p = PageResult.normalizePage(page);
        int s = PageResult.normalizeSize(size);
        List<String> knowledgeList = splitKnowledge(knowledge);
        String kw = (keyword == null || keyword.isBlank()) ? null : keyword.trim();

        long total = questionMapper.countByFilter(teacherId, typeId, difficultyMin, difficultyMax, knowledgeList, kw);
        if (total <= 0) {
            return PageResult.empty(p, s);
        }
        List<Question> list = questionMapper.selectByFilter(teacherId, typeId, difficultyMin, difficultyMax,
                knowledgeList, kw, PageResult.offset(p, s), s);
        List<QuestionVO> vos = new ArrayList<>(list.size());
        for (Question q : list) {
            vos.add(toVO(q, null));
        }
        return PageResult.of(vos, total, p, s);
    }

    @Override
    public QuestionVO getDetail(Long teacherId, Long questionId) {
        Question question = requireOwnedQuestion(teacherId, questionId);
        List<QuestionOption> options = questionOptionMapper.selectByQuestionId(question.getId());
        return toVO(question, options);
    }

    @Override
    public Question requireOwnedQuestion(Long teacherId, Long questionId) {
        if (questionId == null) {
            throw BizException.badRequest("题目 ID 不能为空");
        }
        Question question = questionMapper.selectByIdAndTeacher(questionId, teacherId);
        if (question == null || !question.isActive()) {
            throw BizException.notFound("题目不存在或无权访问");
        }
        return question;
    }

    @Override
    public QuestionStatVO stat(Long teacherId) {
        List<QuestionType> types = questionQueryMapper.selectTypeStats(teacherId);
        QuestionStatVO stat = new QuestionStatVO();
        QuestionStatVO.GroupStat group = stat.getGroup();
        int total = 0;

        for (QuestionType type : types) {
            int available = type.getQuestionCount() == null ? 0 : type.getQuestionCount();
            QuestionStatVO.TypeStatItem item = new QuestionStatVO.TypeStatItem();
            item.setTypeId(type.getId());
            item.setName(type.getName());
            item.setAnswerForm(type.getAnswerForm());
            item.setAvailable(available);
            item.setObjective(AnswerForm.isObjective(type.getAnswerForm()));
            stat.getTypes().add(item);

            total += available;
            if (AnswerForm.SINGLE.equals(type.getAnswerForm()) || AnswerForm.MULTI.equals(type.getAnswerForm())) {
                group.setChoice(group.getChoice() + available);
            } else if (AnswerForm.JUDGE.equals(type.getAnswerForm())) {
                group.setJudge(group.getJudge() + available);
            } else if (AnswerForm.TEXT.equals(type.getAnswerForm())) {
                group.setSubjective(group.getSubjective() + available);
            }
        }
        stat.setTotal(total);
        return stat;
    }

    // ================= 变更 =================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuestionVO createQuestion(Long teacherId, QuestionSaveRequest request) {
        if (request == null) {
            throw BizException.badRequest("请填写题目信息");
        }
        QuestionType type = questionTypeService.requireUsableType(teacherId, request.getTypeId());
        QuestionValidator.Result result = validateRequest(type, request);
        String stem = request.getStem().trim();
        String stemHash = HashUtil.stemHash(stem);

        // F-36：同教师下题干哈希相同视为重复，新增时拒绝
        Question duplicated = questionMapper.selectByStemHash(teacherId, stemHash);
        if (duplicated != null) {
            throw BizException.conflict("题库中已存在相同题干的题目（ID " + duplicated.getId() + "），请勿重复添加");
        }

        Question question = new Question();
        question.setTypeId(type.getId());
        question.setTeacherId(teacherId);
        question.setStem(stem);
        question.setStemHash(stemHash);
        question.setAnswer(result.getNormalizedAnswer());
        question.setReferenceAnswer(trimToNull(request.getReferenceAnswer()));
        question.setRubric(trimToNull(request.getRubric()));
        question.setAnalysis(trimToNull(request.getAnalysis()));
        question.setDifficulty(result.getDifficulty());
        question.setKnowledge(trimToNull(request.getKnowledge()));
        question.setDefaultScore(result.getDefaultScore());
        question.setEnabled(1);
        questionMapper.insert(question);

        insertOptions(question.getId(), result.getNormalizedOptions());

        log.info("教师新增题目 questionId={} teacherId={} typeId={}", question.getId(), teacherId, type.getId());
        return getDetail(teacherId, question.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuestionVO updateQuestion(Long teacherId, QuestionSaveRequest request) {
        if (request == null || request.getId() == null) {
            throw BizException.badRequest("题目 ID 不能为空");
        }
        Question exists = requireOwnedQuestion(teacherId, request.getId());
        QuestionType type = questionTypeService.requireUsableType(teacherId, request.getTypeId());
        QuestionValidator.Result result = validateRequest(type, request);
        String stem = request.getStem().trim();
        String stemHash = HashUtil.stemHash(stem);

        Question duplicated = questionMapper.selectByStemHash(teacherId, stemHash);
        if (duplicated != null && !duplicated.getId().equals(exists.getId())) {
            throw BizException.conflict("题库中已存在相同题干的题目（ID " + duplicated.getId() + "），请勿重复添加");
        }

        Question update = new Question();
        update.setId(exists.getId());
        update.setTeacherId(teacherId);
        update.setTypeId(type.getId());
        update.setStem(stem);
        update.setStemHash(stemHash);
        update.setAnswer(result.getNormalizedAnswer());
        update.setReferenceAnswer(trimToNull(request.getReferenceAnswer()));
        update.setRubric(trimToNull(request.getRubric()));
        update.setAnalysis(trimToNull(request.getAnalysis()));
        update.setDifficulty(result.getDifficulty());
        update.setKnowledge(trimToNull(request.getKnowledge()));
        update.setDefaultScore(result.getDefaultScore());
        int rows = questionMapper.update(update);
        if (rows == 0) {
            throw BizException.notFound("题目不存在或无权操作");
        }

        // 选项整体重建：is_correct 由 answer 统一回填
        questionOptionMapper.deleteByQuestionId(exists.getId());
        insertOptions(exists.getId(), result.getNormalizedOptions());

        log.info("教师编辑题目 questionId={} teacherId={} typeId={}", exists.getId(), teacherId, type.getId());
        return getDetail(teacherId, exists.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteQuestions(Long teacherId, List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw BizException.badRequest("请选择要删除的题目");
        }
        if (ids.size() > MAX_BATCH) {
            throw BizException.badRequest("单次最多删除 " + MAX_BATCH + " 道题目");
        }
        List<Long> distinctIds = ids.stream().filter(id -> id != null).distinct().collect(Collectors.toList());
        if (distinctIds.isEmpty()) {
            throw BizException.badRequest("请选择要删除的题目");
        }
        int rows = questionMapper.softDelete(distinctIds, teacherId);
        log.info("教师批量软删除题目 teacherId={} requested={} affected={}", teacherId, distinctIds.size(), rows);
        return rows;
    }

    // ================= 内部方法 =================

    private QuestionValidator.Result validateRequest(QuestionType type, QuestionSaveRequest request) {
        QuestionDraft draft = new QuestionDraft();
        draft.setAnswerForm(type.getAnswerForm());
        draft.setStem(request.getStem());
        draft.setOptionsPresent(request.getOptions() != null && !request.getOptions().isEmpty());
        draft.setOptions(request.getOptions());
        draft.setAnswerPresent(request.getAnswer() != null && !request.getAnswer().isBlank());
        draft.setAnswer(request.getAnswer());
        draft.setReferenceAnswer(request.getReferenceAnswer());
        draft.setRubric(request.getRubric());
        draft.setAnalysis(request.getAnalysis());
        draft.setKnowledge(request.getKnowledge());
        draft.setDifficultyPresent(request.getDifficulty() != null);
        draft.setDifficulty(request.getDifficulty());
        draft.setDefaultScorePresent(request.getDefaultScore() != null);
        draft.setDefaultScore(request.getDefaultScore());

        QuestionValidator.Result result = QuestionValidator.validate(draft);
        if (!result.isValid()) {
            String reasons = result.getIssues().stream()
                    .map(QuestionValidator.Issue::getReason)
                    .collect(Collectors.joining("；"));
            throw BizException.badRequest(reasons);
        }
        return result;
    }

    private void insertOptions(Long questionId, List<OptionItem> options) {
        if (options == null || options.isEmpty()) {
            return;
        }
        List<QuestionOption> entities = new ArrayList<>(options.size());
        for (int i = 0; i < options.size(); i++) {
            OptionItem item = options.get(i);
            QuestionOption option = new QuestionOption();
            option.setQuestionId(questionId);
            option.setLabel(item.getLabel());
            option.setContent(item.getContent());
            option.setIsCorrect(item.getIsCorrect() == null ? 0 : item.getIsCorrect());
            option.setSortOrder(i + 1);
            entities.add(option);
        }
        questionOptionMapper.batchInsert(entities);
    }

    /** 知识点支持逗号 / 顿号分隔的多值筛选 */
    private List<String> splitKnowledge(String knowledge) {
        if (knowledge == null || knowledge.isBlank()) {
            return null;
        }
        List<String> list = Arrays.stream(knowledge.split("[,，、;；\\s]+"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .collect(Collectors.toList());
        return list.isEmpty() ? null : list;
    }

    private QuestionVO toVO(Question q, List<QuestionOption> options) {
        QuestionVO vo = new QuestionVO();
        vo.setId(q.getId());
        vo.setTypeId(q.getTypeId());
        vo.setTypeName(q.getTypeName());
        vo.setAnswerForm(q.getAnswerForm());
        vo.setObjective(AnswerForm.isObjective(q.getAnswerForm()));
        vo.setStem(q.getStem());
        vo.setAnswer(q.getAnswer());
        vo.setAnalysis(q.getAnalysis());
        vo.setDifficulty(q.getDifficulty());
        vo.setKnowledge(q.getKnowledge());
        vo.setDefaultScore(q.getDefaultScore() == null ? BigDecimal.ONE : q.getDefaultScore());
        vo.setReferenceAnswer(q.getReferenceAnswer());
        vo.setRubric(q.getRubric());
        vo.setEnabled(q.getEnabled());
        vo.setCreatedAt(q.getCreatedAt());
        vo.setUpdatedAt(q.getUpdatedAt());
        if (options != null) {
            List<OptionItem> items = new ArrayList<>(options.size());
            for (QuestionOption option : options) {
                OptionItem item = new OptionItem();
                item.setLabel(option.getLabel());
                item.setContent(option.getContent());
                item.setIsCorrect(option.getIsCorrect());
                items.add(item);
            }
            vo.setOptions(items);
        }
        return vo;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim();
        return v.isEmpty() ? null : v;
    }
}

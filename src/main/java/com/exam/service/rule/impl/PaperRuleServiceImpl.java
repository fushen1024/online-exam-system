package com.exam.service.rule.impl;

import com.exam.common.AnswerForm;
import com.exam.common.BizException;
import com.exam.dto.rule.RuleBankStatVO;
import com.exam.dto.rule.RuleItemRequest;
import com.exam.dto.rule.RuleItemVO;
import com.exam.dto.rule.RuleSaveRequest;
import com.exam.dto.rule.RuleValidateResult;
import com.exam.dto.rule.RuleVO;
import com.exam.entity.PaperRule;
import com.exam.entity.PaperRuleItem;
import com.exam.entity.QuestionType;
import com.exam.mapper.ExamMapper;
import com.exam.mapper.PaperRuleItemMapper;
import com.exam.mapper.PaperRuleMapper;
import com.exam.mapper.QuestionQueryMapper;
import com.exam.service.rule.PaperRuleService;
import com.exam.service.rule.RuleValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 组卷规则服务实现。
 */
@Service
public class PaperRuleServiceImpl implements PaperRuleService {

    private static final Logger log = LoggerFactory.getLogger(PaperRuleServiceImpl.class);

    /** 复制规则时的名称后缀 */
    private static final String COPY_SUFFIX = "（副本）";

    private final PaperRuleMapper paperRuleMapper;
    private final PaperRuleItemMapper paperRuleItemMapper;
    private final QuestionQueryMapper questionQueryMapper;
    private final ExamMapper examMapper;
    private final RuleValidator ruleValidator;

    @Autowired
    public PaperRuleServiceImpl(PaperRuleMapper paperRuleMapper,
                                PaperRuleItemMapper paperRuleItemMapper,
                                QuestionQueryMapper questionQueryMapper,
                                ExamMapper examMapper,
                                RuleValidator ruleValidator) {
        this.paperRuleMapper = paperRuleMapper;
        this.paperRuleItemMapper = paperRuleItemMapper;
        this.questionQueryMapper = questionQueryMapper;
        this.examMapper = examMapper;
        this.ruleValidator = ruleValidator;
    }

    // ================= 查询 =================

    @Override
    public List<RuleVO> listRules(Long teacherId) {
        List<PaperRule> rules = paperRuleMapper.selectByTeacher(teacherId);
        List<RuleVO> vos = new ArrayList<>(rules == null ? 0 : rules.size());
        if (rules == null || rules.isEmpty()) {
            return vos;
        }
        List<Long> ruleIds = new ArrayList<>(rules.size());
        for (PaperRule rule : rules) {
            ruleIds.add(rule.getId());
        }
        List<PaperRuleItem> allItems = paperRuleItemMapper.selectByRuleIds(ruleIds);
        Map<Long, List<PaperRuleItem>> itemsByRule = new HashMap<>();
        if (allItems != null) {
            for (PaperRuleItem item : allItems) {
                itemsByRule.computeIfAbsent(item.getRuleId(), k -> new ArrayList<>()).add(item);
            }
        }
        for (PaperRule rule : rules) {
            RuleVO vo = toVO(rule, itemsByRule.get(rule.getId()), false, teacherId);
            vos.add(vo);
        }
        return vos;
    }

    @Override
    public RuleVO getDetail(Long teacherId, Long ruleId) {
        PaperRule rule = requireOwnedRule(teacherId, ruleId);
        List<PaperRuleItem> items = paperRuleItemMapper.selectByRuleId(rule.getId());
        return toVO(rule, items, true, teacherId);
    }

    @Override
    public List<PaperRuleItem> listItems(Long ruleId) {
        return paperRuleItemMapper.selectByRuleId(ruleId);
    }

    @Override
    public PaperRule requireOwnedRule(Long teacherId, Long ruleId) {
        if (ruleId == null) {
            throw BizException.badRequest("规则 ID 不能为空");
        }
        PaperRule rule = paperRuleMapper.selectByIdAndTeacher(ruleId, teacherId);
        if (rule == null) {
            throw BizException.notFound("组卷规则不存在或无权访问");
        }
        return rule;
    }

    @Override
    public RuleBankStatVO statBank(Long teacherId) {
        List<QuestionType> types = questionQueryMapper.selectTypeStats(teacherId);
        RuleBankStatVO stat = new RuleBankStatVO();
        RuleBankStatVO.GroupStat group = stat.getGroup();
        int total = 0;

        if (types != null) {
            for (QuestionType type : types) {
                int available = type.getQuestionCount() == null ? 0 : type.getQuestionCount();
                RuleBankStatVO.TypeStat item = new RuleBankStatVO.TypeStat();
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
        }
        stat.setTotal(total);
        return stat;
    }

    // ================= 变更 =================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RuleVO saveRule(Long teacherId, RuleSaveRequest request) {
        if (request == null) {
            throw BizException.badRequest("请填写规则信息");
        }
        // 依次全部校验，任一失败整体拒绝（409，data 含全部问题项）
        ruleValidator.validateOrThrow(teacherId, request);

        PaperRule rule = new PaperRule();
        rule.setTeacherId(teacherId);
        rule.setName(request.getName().trim());
        rule.setTotalScore(request.getTotalScore());
        rule.setSuggestDuration(request.getSuggestDuration());
        rule.setDescription(trimToNull(request.getDescription()));

        if (request.getId() == null) {
            paperRuleMapper.insert(rule);
            log.info("教师新增组卷规则 ruleId={} teacherId={} name={}", rule.getId(), teacherId, rule.getName());
        } else {
            PaperRule exists = requireOwnedRule(teacherId, request.getId());
            rule.setId(exists.getId());
            int rows = paperRuleMapper.update(rule);
            if (rows == 0) {
                throw BizException.notFound("组卷规则不存在或无权操作");
            }
            // 明细整体重建
            paperRuleItemMapper.deleteByRuleId(exists.getId());
            log.info("教师编辑组卷规则 ruleId={} teacherId={} name={}", exists.getId(), teacherId, rule.getName());
        }

        insertItems(rule.getId(), request.getItems());
        return getDetail(teacherId, rule.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RuleVO copyRule(Long teacherId, Long ruleId) {
        PaperRule source = requireOwnedRule(teacherId, ruleId);
        List<PaperRuleItem> items = paperRuleItemMapper.selectByRuleId(source.getId());
        if (items == null || items.isEmpty()) {
            throw BizException.conflict("该规则没有明细，无法复制");
        }

        PaperRule copy = new PaperRule();
        copy.setTeacherId(teacherId);
        copy.setName(buildCopyName(source.getName()));
        copy.setTotalScore(source.getTotalScore());
        copy.setSuggestDuration(source.getSuggestDuration());
        copy.setDescription(source.getDescription());
        paperRuleMapper.insert(copy);

        List<PaperRuleItem> copies = new ArrayList<>(items.size());
        for (PaperRuleItem item : items) {
            PaperRuleItem target = new PaperRuleItem();
            target.setRuleId(copy.getId());
            target.setTypeId(item.getTypeId());
            target.setQuestionCount(item.getQuestionCount());
            target.setScorePerQuestion(item.getScorePerQuestion());
            target.setDifficultyMin(item.getDifficultyMin());
            target.setDifficultyMax(item.getDifficultyMax());
            target.setKnowledgeFilter(item.getKnowledgeFilter());
            target.setSortOrder(item.getSortOrder());
            copies.add(target);
        }
        paperRuleItemMapper.insertBatch(copies);

        log.info("教师复制组卷规则 sourceRuleId={} newRuleId={} teacherId={}", source.getId(), copy.getId(), teacherId);
        return getDetail(teacherId, copy.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRule(Long teacherId, Long ruleId) {
        PaperRule rule = requireOwnedRule(teacherId, ruleId);
        // F-54：已被考试引用的规则不可删除
        int examCount = examMapper.countByRuleId(rule.getId());
        if (examCount > 0) {
            throw BizException.conflict("该规则已被 " + examCount + " 场考试引用，不可删除");
        }
        paperRuleItemMapper.deleteByRuleId(rule.getId());
        int rows = paperRuleMapper.deleteByIdAndTeacher(rule.getId(), teacherId);
        if (rows == 0) {
            throw BizException.notFound("组卷规则不存在或无权操作");
        }
        log.info("教师删除组卷规则 ruleId={} teacherId={}", rule.getId(), teacherId);
    }

    @Override
    public RuleValidateResult validate(Long teacherId, RuleSaveRequest request) {
        return ruleValidator.validate(teacherId, request);
    }

    // ================= 内部方法 =================

    private void insertItems(Long ruleId, List<RuleItemRequest> items) {
        List<PaperRuleItem> entities = new ArrayList<>(items.size());
        for (int i = 0; i < items.size(); i++) {
            RuleItemRequest req = items.get(i);
            PaperRuleItem item = new PaperRuleItem();
            item.setRuleId(ruleId);
            item.setTypeId(req.getTypeId());
            item.setQuestionCount(req.getQuestionCount());
            item.setScorePerQuestion(req.getScorePerQuestion());
            item.setDifficultyMin(req.getDifficultyMin());
            item.setDifficultyMax(req.getDifficultyMax());
            item.setKnowledgeFilter(trimToNull(req.getKnowledgeFilter()));
            item.setSortOrder(i + 1);
            entities.add(item);
        }
        paperRuleItemMapper.insertBatch(entities);
    }

    private RuleVO toVO(PaperRule rule, List<PaperRuleItem> items, boolean withAvailable, Long teacherId) {
        RuleVO vo = new RuleVO();
        vo.setId(rule.getId());
        vo.setName(rule.getName());
        vo.setTotalScore(rule.getTotalScore());
        vo.setSuggestDuration(rule.getSuggestDuration());
        vo.setDescription(rule.getDescription());
        vo.setCreatedAt(rule.getCreatedAt());
        vo.setUpdatedAt(rule.getUpdatedAt());
        vo.setExamCount(rule.getExamCount() == null ? 0 : rule.getExamCount());

        if (items != null) {
            for (PaperRuleItem item : items) {
                RuleItemVO itemVO = new RuleItemVO();
                itemVO.setId(item.getId());
                itemVO.setRuleId(item.getRuleId());
                itemVO.setTypeId(item.getTypeId());
                itemVO.setTypeName(item.getTypeName());
                itemVO.setAnswerForm(item.getAnswerForm());
                itemVO.setQuestionCount(item.getQuestionCount());
                itemVO.setScorePerQuestion(item.getScorePerQuestion());
                itemVO.setDifficultyMin(item.getDifficultyMin());
                itemVO.setDifficultyMax(item.getDifficultyMax());
                itemVO.setKnowledgeFilter(item.getKnowledgeFilter());
                itemVO.setSortOrder(item.getSortOrder());
                if (withAvailable) {
                    itemVO.setAvailable(questionQueryMapper.countAvailable(teacherId, item.getTypeId(),
                            item.getDifficultyMin(), item.getDifficultyMax(),
                            RuleValidator.splitKnowledge(item.getKnowledgeFilter())));
                }
                vo.getItems().add(itemVO);
            }
        }
        return vo;
    }

    /** 复制名称：追加后缀并保证不超过 100 位 */
    private String buildCopyName(String sourceName) {
        String base = sourceName == null ? "组卷规则" : sourceName.trim();
        if (base.length() + COPY_SUFFIX.length() > 100) {
            base = base.substring(0, 100 - COPY_SUFFIX.length());
        }
        return base + COPY_SUFFIX;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim();
        return v.isEmpty() ? null : v;
    }
}

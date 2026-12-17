package com.exam.service.rule;

import com.exam.common.BizException;
import com.exam.dto.rule.RuleItemRequest;
import com.exam.dto.rule.RuleProblem;
import com.exam.dto.rule.RuleSaveRequest;
import com.exam.dto.rule.RuleValidateResult;
import com.exam.entity.QuestionType;
import com.exam.mapper.QuestionQueryMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 组卷规则校验器（docs/01 F-52、F-53；docs/04 1.3）。
 * <p>
 * 保存规则时**依次全部校验**，任何一项失败则整体拒绝，并返回全部问题项，
 * 便于教师一次性修正。
 * <p>
 * 校验顺序：
 * <ol>
 *   <li>规则名非空</li>
 *   <li>明细至少 1 条</li>
 *   <li>{@code questionCount > 0}</li>
 *   <li>{@code scorePerQuestion > 0}</li>
 *   <li>{@code difficultyMin ≤ difficultyMax}（都非空时）</li>
 *   <li>{@code Σ(count × score) = totalScore}</li>
 *   <li>每条明细的可用题量 ≥ 要求数量（按难度区间 + 知识点**精确统计**）</li>
 * </ol>
 */
@Component
public class RuleValidator {

    /** 规则名最大长度 */
    private static final int MAX_NAME = 100;
    /** 描述最大长度 */
    private static final int MAX_DESCRIPTION = 255;
    /** 知识点过滤最大长度 */
    private static final int MAX_KNOWLEDGE_FILTER = 255;

    private final QuestionQueryMapper questionQueryMapper;

    @Autowired
    public RuleValidator(QuestionQueryMapper questionQueryMapper) {
        this.questionQueryMapper = questionQueryMapper;
    }

    /**
     * 校验规则请求，收集全部问题项（不遇错即停）。
     *
     * @param teacherId 教师 ID（题库范围）
     * @param request   规则请求
     */
    public RuleValidateResult validate(Long teacherId, RuleSaveRequest request) {
        RuleValidateResult result = new RuleValidateResult();
        if (request == null) {
            result.getMessages().add("请填写规则信息");
            result.setValid(false);
            return result;
        }

        // 1. 规则名非空
        String name = request.getName() == null ? null : request.getName().trim();
        if (name == null || name.isEmpty()) {
            result.getMessages().add("请填写规则名称");
        } else if (name.length() > MAX_NAME) {
            result.getMessages().add("规则名称不能超过 " + MAX_NAME + " 位");
        }

        if (request.getDescription() != null && request.getDescription().trim().length() > MAX_DESCRIPTION) {
            result.getMessages().add("规则描述不能超过 " + MAX_DESCRIPTION + " 位");
        }

        if (request.getTotalScore() == null) {
            result.getMessages().add("请填写总分");
        } else if (request.getTotalScore().compareTo(BigDecimal.ZERO) <= 0) {
            result.getMessages().add("总分必须大于 0");
        }

        if (request.getSuggestDuration() == null) {
            result.getMessages().add("请填写建议时长");
        } else if (request.getSuggestDuration() <= 0) {
            result.getMessages().add("建议时长必须大于 0");
        }

        // 2. 明细至少 1 条
        List<RuleItemRequest> items = request.getItems();
        if (items == null || items.isEmpty()) {
            result.getMessages().add("至少需要一个题型");
            result.setValid(false);
            return result;
        }

        BigDecimal sum = BigDecimal.ZERO;
        boolean countAndScoreValid = true;
        Set<Long> usedTypes = new HashSet<>();

        for (int i = 0; i < items.size(); i++) {
            RuleItemRequest item = items.get(i);
            if (item == null) {
                result.getMessages().add("第 " + (i + 1) + " 条明细内容为空");
                countAndScoreValid = false;
                continue;
            }

            Long typeId = item.getTypeId();
            String typeName = resolveTypeName(teacherId, typeId, result, i + 1);
            if (typeId != null && !usedTypes.add(typeId)) {
                result.getMessages().add(prefix(typeName, i + 1) + "同一题型在一份组卷规则中只能配置一次");
            }

            // 3. questionCount > 0
            Integer count = item.getQuestionCount();
            boolean countValid = count != null && count > 0;
            if (!countValid) {
                result.getMessages().add(prefix(typeName, i + 1) + "抽取数量必须大于 0");
                countAndScoreValid = false;
            }

            // 4. scorePerQuestion > 0
            BigDecimal score = item.getScorePerQuestion();
            boolean scoreValid = score != null && score.compareTo(BigDecimal.ZERO) > 0;
            if (!scoreValid) {
                result.getMessages().add(prefix(typeName, i + 1) + "每题分值必须大于 0");
                countAndScoreValid = false;
            }

            // 5. difficultyMin ≤ difficultyMax（都非空时）
            Integer min = item.getDifficultyMin();
            Integer max = item.getDifficultyMax();
            if (min != null && max != null && min > max) {
                result.getMessages().add(prefix(typeName, i + 1) + "难度区间不合法");
            }

            if (item.getKnowledgeFilter() != null
                    && item.getKnowledgeFilter().trim().length() > MAX_KNOWLEDGE_FILTER) {
                result.getMessages().add(prefix(typeName, i + 1) + "知识点过滤不能超过 " + MAX_KNOWLEDGE_FILTER + " 位");
            }

            if (countValid && scoreValid) {
                sum = sum.add(score.multiply(BigDecimal.valueOf(count)));
            }

            // 7. 题量边界校验：按明细的难度区间与知识点过滤精确统计可用题量
            if (item.getTypeId() != null && countValid) {
                int available = questionQueryMapper.countAvailable(teacherId, item.getTypeId(),
                        min, max, splitKnowledge(item.getKnowledgeFilter()));
                result.getAvailableByIndex().put(i, available);
                if (count > available) {
                    result.getProblems().add(new RuleProblem(item.getTypeId(),
                            typeName == null ? "题型 " + item.getTypeId() : typeName, count, available));
                    result.getMessages().add((typeName == null ? "题型 " + item.getTypeId() : typeName)
                            + "需要 " + count + " 题，题库当前可用 " + available + " 题");
                }
            }
        }

        // 6. Σ(count × score) = totalScore
        if (countAndScoreValid && request.getTotalScore() != null
                && request.getTotalScore().compareTo(BigDecimal.ZERO) > 0
                && sum.compareTo(request.getTotalScore()) != 0) {
            result.getMessages().add("各题型总分 " + formatNumber(sum)
                    + " 与设定的总分 " + formatNumber(request.getTotalScore()) + " 不一致");
        }

        result.setValid(result.getMessages().isEmpty() && result.getProblems().isEmpty());
        return result;
    }

    /** 校验失败时抛出 409，data 含全部问题项 */
    public void validateOrThrow(Long teacherId, RuleSaveRequest request) {
        RuleValidateResult result = validate(teacherId, request);
        if (!result.isValid()) {
            throw BizException.conflict(result.summaryMessage(), result.toData());
        }
    }

    // ================= 内部方法 =================

    /** 取题型名；题型不存在或不属于本人时追加问题项并返回 null */
    private String resolveTypeName(Long teacherId, Long typeId, RuleValidateResult result, int index) {
        if (typeId == null) {
            result.getMessages().add("第 " + index + " 条明细未选择题型");
            return null;
        }
        QuestionType type = questionQueryMapper.selectTypeById(typeId);
        if (type == null || (type.getTeacherId() != null && !type.getTeacherId().equals(teacherId))) {
            result.getMessages().add("第 " + index + " 条明细的题型不存在或无权使用");
            return null;
        }
        return type.getName();
    }

    private String prefix(String typeName, int index) {
        return (typeName == null ? "第 " + index + " 条明细" : typeName) + "：";
    }

    /** 知识点过滤：逗号 / 顿号 / 分号 / 空白分隔，去除空白后返回；无有效值返回 null */
    public static List<String> splitKnowledge(String knowledgeFilter) {
        if (knowledgeFilter == null || knowledgeFilter.isBlank()) {
            return null;
        }
        List<String> list = Arrays.stream(knowledgeFilter.split("[,，、;；\\s]+"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
        return list.isEmpty() ? null : list;
    }

    /** 数值展示：去掉多余的尾随零，如 98.0 → 98 */
    private String formatNumber(BigDecimal value) {
        if (value == null) {
            return "";
        }
        BigDecimal stripped = value.stripTrailingZeros();
        return stripped.scale() < 0 ? stripped.toBigInteger().toString() : stripped.toPlainString();
    }
}

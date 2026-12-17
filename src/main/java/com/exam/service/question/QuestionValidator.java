package com.exam.service.question;

import com.exam.common.AnswerForm;
import com.exam.dto.question.OptionItem;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 题目内容校验器（docs/01 F-32、F-33；docs/06 第 8 章）。
 * <p>
 * 页面新增 / 编辑与 JSON 导入共用同一套规则，保证两条入口口径一致。
 * <p>
 * 校验**收集全部错误**而非遇错即停，便于教师一次性修正。
 */
public final class QuestionValidator {

    /** 题干最大长度 */
    public static final int MAX_STEM = 5000;
    /** 知识点最大长度 */
    public static final int MAX_KNOWLEDGE = 100;
    /** 解析最大长度 */
    public static final int MAX_ANALYSIS = 5000;
    /** 选项内容最大长度 */
    public static final int MAX_OPTION_CONTENT = 1000;
    /** 参考答案 / 评分标准最大长度 */
    public static final int MAX_TEXT_ANSWER = 5000;
    /** 选项数量上限 */
    public static final int MAX_OPTIONS = 10;
    /** 单选题选项数量下限 */
    public static final int MIN_SINGLE_OPTIONS = 2;
    /** 多选题选项数量下限 */
    public static final int MIN_MULTI_OPTIONS = 3;

    // 与 question.default_score 的 DECIMAL(5,1) 保持一致。
    private static final BigDecimal MAX_DEFAULT_SCORE = new BigDecimal("9999.9");

    private QuestionValidator() {
    }

    /** 校验问题项 */
    public static class Issue {
        private final String field;
        private final String reason;

        public Issue(String field, String reason) {
            this.field = field;
            this.reason = reason;
        }

        public String getField() {
            return field;
        }

        public String getReason() {
            return reason;
        }
    }

    /** 校验结果：问题清单 + 规范化后的数据 */
    public static class Result {
        private final List<Issue> issues = new ArrayList<>();
        private String normalizedAnswer;
        private List<OptionItem> normalizedOptions = new ArrayList<>();
        private Integer difficulty = 3;
        private BigDecimal defaultScore = BigDecimal.ONE;

        public boolean isValid() {
            return issues.isEmpty();
        }

        public List<Issue> getIssues() {
            return issues;
        }

        public void addIssue(String field, String reason) {
            issues.add(new Issue(field, reason));
        }

        public String getNormalizedAnswer() {
            return normalizedAnswer;
        }

        public void setNormalizedAnswer(String normalizedAnswer) {
            this.normalizedAnswer = normalizedAnswer;
        }

        public List<OptionItem> getNormalizedOptions() {
            return normalizedOptions;
        }

        public void setNormalizedOptions(List<OptionItem> normalizedOptions) {
            this.normalizedOptions = normalizedOptions;
        }

        public Integer getDifficulty() {
            return difficulty;
        }

        public void setDifficulty(Integer difficulty) {
            this.difficulty = difficulty;
        }

        public BigDecimal getDefaultScore() {
            return defaultScore;
        }

        public void setDefaultScore(BigDecimal defaultScore) {
            this.defaultScore = defaultScore;
        }
    }

    /**
     * 校验一道题目。
     *
     * @param draft 待校验的原始数据（字段是否出现由调用方通过 presence 标记表达）
     */
    public static Result validate(QuestionDraft draft) {
        Result result = new Result();
        if (draft == null) {
            result.addIssue("stem", "缺少题干 stem");
            return result;
        }
        String form = draft.getAnswerForm();
        if (!AnswerForm.isValid(form)) {
            result.addIssue("typeName", "未知答案形态 \"" + form + "\"");
            return result;
        }

        validateCommon(draft, result);

        switch (form) {
            case AnswerForm.SINGLE:
                validateSingle(draft, result);
                break;
            case AnswerForm.MULTI:
                validateMulti(draft, result);
                break;
            case AnswerForm.JUDGE:
                validateJudge(draft, result);
                break;
            default:
                validateText(draft, result);
                break;
        }
        return result;
    }

    // ================= 通用校验 =================

    private static void validateCommon(QuestionDraft draft, Result result) {
        String stem = draft.getStem();
        if (stem == null || stem.isBlank()) {
            result.addIssue("stem", "缺少题干 stem");
        } else if (stem.trim().length() > MAX_STEM) {
            result.addIssue("stem", "题干超过 " + MAX_STEM + " 字符");
        }

        if (draft.isDifficultyPresent()) {
            Integer difficulty = draft.getDifficulty();
            if (difficulty == null || difficulty < 1 || difficulty > 5) {
                result.addIssue("difficulty", "难度必须是 1–5 的整数");
            } else {
                result.setDifficulty(difficulty);
            }
        }

        if (draft.isDefaultScorePresent()) {
            BigDecimal score = draft.getDefaultScore();
            if (score == null || score.signum() <= 0 || score.compareTo(MAX_DEFAULT_SCORE) > 0
                    || score.stripTrailingZeros().scale() > 1) {
                result.addIssue("defaultScore", "分值必须是 0.1–9999.9，且最多一位小数");
            } else {
                result.setDefaultScore(score);
            }
        }

        String knowledge = draft.getKnowledge();
        if (knowledge != null && knowledge.trim().length() > MAX_KNOWLEDGE) {
            result.addIssue("knowledge", "知识点超过 " + MAX_KNOWLEDGE + " 字符");
        }

        String analysis = draft.getAnalysis();
        if (analysis != null && analysis.trim().length() > MAX_ANALYSIS) {
            result.addIssue("analysis", "解析超过 " + MAX_ANALYSIS + " 字符");
        }
    }

    // ================= 单选题 =================

    private static void validateSingle(QuestionDraft draft, Result result) {
        rejectTextAnswerFields(draft, result, "单选题");

        List<OptionItem> options = draft.getOptions();
        if (options == null || options.isEmpty()) {
            result.addIssue("options", "单选题必须提供选项");
            return;
        }
        if (options.size() < MIN_SINGLE_OPTIONS || options.size() > MAX_OPTIONS) {
            result.addIssue("options", "单选题选项数量必须在 "
                    + MIN_SINGLE_OPTIONS + "–" + MAX_OPTIONS + " 之间");
        }
        Set<String> labels = validateOptions(options, result);

        String raw = draft.getAnswer();
        if (raw == null || raw.isBlank()) {
            result.addIssue("answer", "单选题缺少正确答案");
            return;
        }
        List<String> tokens = splitAnswer(raw);
        if (tokens.size() != 1 || tokens.get(0).length() != 1 || !isLetter(tokens.get(0))) {
            result.addIssue("answer", "单选题必须恰好有 1 个正确答案，当前答案 \""
                    + raw.trim() + "\" 包含 " + tokens.size() + " 个");
            return;
        }
        String label = tokens.get(0);
        if (!labels.contains(label)) {
            result.addIssue("answer", "正确答案 \"" + label + "\" 不在选项中");
            return;
        }
        result.setNormalizedAnswer(label);
        result.setNormalizedOptions(fillCorrect(options, Set.of(label)));
    }

    // ================= 多选题 =================

    private static void validateMulti(QuestionDraft draft, Result result) {
        rejectTextAnswerFields(draft, result, "多选题");

        List<OptionItem> options = draft.getOptions();
        if (options == null || options.isEmpty()) {
            result.addIssue("options", "多选题必须提供选项");
            return;
        }
        if (options.size() < MIN_MULTI_OPTIONS || options.size() > MAX_OPTIONS) {
            result.addIssue("options", "多选题选项数量必须在 "
                    + MIN_MULTI_OPTIONS + "–" + MAX_OPTIONS + " 之间");
        }
        Set<String> labels = validateOptions(options, result);

        String raw = draft.getAnswer();
        if (raw == null || raw.isBlank()) {
            result.addIssue("answer", "多选题缺少正确答案");
            return;
        }
        List<String> tokens = splitAnswer(raw);
        if (tokens.size() < 2) {
            result.addIssue("answer", "多选题至少需要 2 个正确答案");
            return;
        }
        Set<String> distinct = new LinkedHashSet<>();
        for (String token : tokens) {
            if (!distinct.add(token)) {
                result.addIssue("answer", "正确答案重复：\"" + token + "\"");
                return;
            }
        }
        for (String token : distinct) {
            if (token.length() != 1 || !isLetter(token) || !labels.contains(token)) {
                result.addIssue("answer", "正确答案 \"" + token + "\" 不在选项中");
                return;
            }
        }
        String normalized = AnswerForm.normalizeAnswer(AnswerForm.MULTI, raw);
        result.setNormalizedAnswer(normalized);
        result.setNormalizedOptions(fillCorrect(options, distinct));
    }

    // ================= 判断题 =================

    private static void validateJudge(QuestionDraft draft, Result result) {
        if (draft.isOptionsPresent()) {
            result.addIssue("options", "判断题不应包含选项");
        }
        rejectTextAnswerFields(draft, result, "判断题");

        String raw = draft.getAnswer();
        if (raw == null || raw.isBlank()) {
            result.addIssue("answer", "判断题缺少正确答案");
            return;
        }
        String normalized = AnswerForm.normalizeJudge(raw);
        if (normalized == null) {
            result.addIssue("answer", "判断题答案必须是 T 或 F");
            return;
        }
        result.setNormalizedAnswer(normalized);
        result.setNormalizedOptions(new ArrayList<>());
    }

    // ================= 主观题 =================

    private static void validateText(QuestionDraft draft, Result result) {
        if (draft.isOptionsPresent()) {
            result.addIssue("options", "主观题不应包含选项");
        }
        if (draft.isAnswerPresent()) {
            result.addIssue("answer", "主观题不应包含 answer 字段");
        }

        String reference = draft.getReferenceAnswer();
        String rubric = draft.getRubric();
        boolean hasReference = reference != null && !reference.isBlank();
        boolean hasRubric = rubric != null && !rubric.isBlank();
        if (!hasReference && !hasRubric) {
            result.addIssue("referenceAnswer", "主观题至少需要参考答案或评分标准之一");
        }
        if (hasReference && reference.trim().length() > MAX_TEXT_ANSWER) {
            result.addIssue("referenceAnswer", "参考答案超过 " + MAX_TEXT_ANSWER + " 字符");
        }
        if (hasRubric && rubric.trim().length() > MAX_TEXT_ANSWER) {
            result.addIssue("rubric", "评分标准超过 " + MAX_TEXT_ANSWER + " 字符");
        }
        result.setNormalizedAnswer(null);
        result.setNormalizedOptions(new ArrayList<>());
    }

    // ================= 选项校验 =================

    /**
     * 校验选项标签与内容，返回合法标签集合。
     */
    private static Set<String> validateOptions(List<OptionItem> options, Result result) {
        Set<String> labels = new LinkedHashSet<>();
        Set<String> seen = new LinkedHashSet<>();

        for (OptionItem option : options) {
            String label = option == null ? null : normalizeLabel(option.getLabel());
            if (label == null) {
                result.addIssue("options", "选项标签必须从 A 开始连续递增");
                continue;
            }
            if (!seen.add(label)) {
                result.addIssue("options", "选项标签重复：\"" + label + "\"");
            }
            labels.add(label);

            String content = option.getContent();
            if (content == null || content.isBlank()) {
                result.addIssue("options", "选项 " + label + " 的内容为空");
            } else if (content.trim().length() > MAX_OPTION_CONTENT) {
                result.addIssue("options", "选项 " + label + " 的内容超过 " + MAX_OPTION_CONTENT + " 字符");
            }
        }

        // 标签必须从 A 开始连续递增
        if (seen.size() == options.size()) {
            for (int i = 0; i < options.size(); i++) {
                String expected = String.valueOf((char) ('A' + i));
                String actual = normalizeLabel(options.get(i).getLabel());
                if (!expected.equals(actual)) {
                    result.addIssue("options", "选项标签必须从 A 开始连续递增，当前缺少 " + expected);
                    break;
                }
            }
        }
        return labels;
    }

    /** 按正确答案回填 is_correct，并按数组顺序重建 sort_order */
    private static List<OptionItem> fillCorrect(List<OptionItem> options, Set<String> correctLabels) {
        List<OptionItem> normalized = new ArrayList<>(options.size());
        for (OptionItem option : options) {
            OptionItem item = new OptionItem();
            String label = normalizeLabel(option.getLabel());
            item.setLabel(label);
            item.setContent(option.getContent() == null ? null : option.getContent().trim());
            item.setIsCorrect(correctLabels.contains(label) ? 1 : 0);
            normalized.add(item);
        }
        return normalized;
    }

    private static void rejectTextAnswerFields(QuestionDraft draft, Result result, String typeLabel) {
        if (draft.getReferenceAnswer() != null && !draft.getReferenceAnswer().isBlank()) {
            result.addIssue("referenceAnswer", typeLabel + "不应包含参考答案");
        }
        if (draft.getRubric() != null && !draft.getRubric().isBlank()) {
            result.addIssue("rubric", typeLabel + "不应包含评分标准");
        }
    }

    // ================= 工具 =================

    /** 拆分答案：允许空格、顿号、中文逗号、分号作为分隔符 */
    public static List<String> splitAnswer(String raw) {
        List<String> tokens = new ArrayList<>();
        if (raw == null) {
            return tokens;
        }
        String[] parts = raw.trim().toUpperCase().split("[,，、;；\\s]+");
        for (String part : parts) {
            String token = part.trim();
            if (!token.isEmpty()) {
                tokens.add(token);
            }
        }
        return tokens;
    }

    private static String normalizeLabel(String label) {
        if (label == null) {
            return null;
        }
        String v = label.trim().toUpperCase();
        return v.isEmpty() ? null : v;
    }

    private static boolean isLetter(String token) {
        return token.length() == 1 && token.charAt(0) >= 'A' && token.charAt(0) <= 'Z';
    }
}

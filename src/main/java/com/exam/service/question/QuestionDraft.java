package com.exam.service.question;

import com.exam.dto.question.OptionItem;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 待校验的题目原始数据。
 * <p>
 * 「字段是否出现」用 presence 标记表达，用于区分「未填」与「不允许出现」，
 * 例如主观题出现 {@code answer} 字段、判断题出现 {@code options} 字段均需报错。
 */
@Data
public class QuestionDraft {

    /** 答案形态：SINGLE / MULTI / JUDGE / TEXT */
    private String answerForm;

    private String stem;

    /** 是否出现了 options 字段（即使为空数组也算出现） */
    private boolean optionsPresent;
    private List<OptionItem> options;

    /** 是否出现了 answer 字段 */
    private boolean answerPresent;
    private String answer;

    private String referenceAnswer;
    private String rubric;
    private String analysis;
    private String knowledge;

    private boolean difficultyPresent;
    private Integer difficulty;

    private boolean defaultScorePresent;
    private BigDecimal defaultScore;
}

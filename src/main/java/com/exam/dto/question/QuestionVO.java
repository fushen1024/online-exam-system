package com.exam.dto.question;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 题目视图对象（列表 / 详情）。
 */
@Data
public class QuestionVO {

    private Long id;
    private Long typeId;
    private String typeName;
    /** SINGLE / MULTI / JUDGE / TEXT */
    private String answerForm;
    /** 该题型能否自动批改 */
    private Boolean objective;

    private String stem;
    private String answer;
    private String analysis;
    private Integer difficulty;
    private String knowledge;
    private BigDecimal defaultScore;

    private String referenceAnswer;
    private String rubric;

    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 选项（按 sort_order 升序） */
    private List<OptionItem> options;
}

package com.exam.entity;

import lombok.Data;

/**
 * 题目选项。表 question_option。
 */
@Data
public class QuestionOption {

    private Long id;
    private Long questionId;
    /** A/B/C/D… */
    private String label;
    private String content;
    private Integer isCorrect;
    private Integer sortOrder;
}

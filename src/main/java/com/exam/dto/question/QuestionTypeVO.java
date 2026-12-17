package com.exam.dto.question;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 题型视图对象（含该题型下的题目数量，F-39）。
 */
@Data
public class QuestionTypeVO {

    private Long id;
    private String name;
    /** SINGLE / MULTI / JUDGE / TEXT */
    private String answerForm;
    /** 是否可自动批改 */
    private Boolean autoGradable;
    /** 是否系统内置题型 */
    private Boolean builtin;
    /** 归属教师 ID，内置题型为 null */
    private Long teacherId;
    private Integer sortOrder;
    private Integer enabled;
    /** 该题型下的可用题目数量 */
    private Integer questionCount;
    private LocalDateTime createdAt;
}

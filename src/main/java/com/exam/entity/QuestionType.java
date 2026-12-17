package com.exam.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 题型字典（含教师自定义）。表 question_type。
 */
@Data
public class QuestionType {

    private Long id;
    private String name;
    /** SINGLE / MULTI / JUDGE / TEXT，决定能否自动批改 */
    private String answerForm;
    /** NULL 表示系统内置题型 */
    private Long teacherId;
    private Integer sortOrder;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ---- 关联统计字段（查询时填充，非表字段） ----
    /** 该题型下的可用题目数量 */
    private Integer questionCount;

    public boolean isBuiltin() {
        return teacherId == null;
    }

    public boolean isActive() {
        return enabled != null && enabled == 1;
    }
}

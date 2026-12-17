package com.exam.dto.question;

import lombok.Data;

/**
 * 新增 / 编辑题型请求（F-38）。
 */
@Data
public class QuestionTypeSaveRequest {

    /** 编辑时必填 */
    private Long id;

    /** 题型名称（必填，2–50 位） */
    private String name;

    /** 答案形态（新增时必填，创建后不可修改） */
    private String answerForm;

    /** 排序值，默认 0 */
    private Integer sortOrder;
}

package com.exam.dto.question;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Data;

/**
 * 题库 JSON 文件中的题型定义（docs/06 第 2 章）。
 * <p>
 * 字段顺序固定，便于人工阅读。
 */
@Data
@JsonPropertyOrder({"name", "answerForm", "sortOrder"})
public class QuestionTypeDto {

    /** 题型名，2–50 位，不可与内置题型重名 */
    private String name;

    /** SINGLE / MULTI / JUDGE / TEXT */
    private String answerForm;

    /** 排序值，默认 0 */
    private Integer sortOrder;
}

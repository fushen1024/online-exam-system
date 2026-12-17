package com.exam.dto.question;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 新增 / 编辑题目请求（F-31 ~ F-33）。
 */
@Data
public class QuestionSaveRequest {

    /** 编辑时必填 */
    private Long id;

    /** 题型 ID（必填） */
    private Long typeId;

    /** 题干（必填，1–5000 字符） */
    private String stem;

    /** 选项列表：SINGLE / MULTI 必填；JUDGE / TEXT 不得传 */
    private List<OptionItem> options;

    /** 正确答案：客观题必填；主观题不得传 */
    private String answer;

    /** 解析 */
    private String analysis;

    /** 难度 1–5，默认 3 */
    private Integer difficulty;

    /** 知识点，≤100 字符 */
    private String knowledge;

    /** 默认分值，>0，默认 1 */
    private BigDecimal defaultScore;

    /** 主观题参考答案 */
    private String referenceAnswer;

    /** 主观题评分标准 */
    private String rubric;
}

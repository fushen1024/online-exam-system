package com.exam.dto.question;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 题库 JSON 文件中的题目（docs/06 第 3 章）。
 * <p>
 * 字段顺序固定；空值字段不输出（{@code NON_NULL}），保证导出后再导入等价。
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({"typeName", "stem", "options", "answer", "referenceAnswer", "rubric",
        "difficulty", "knowledge", "defaultScore", "analysis"})
public class QuestionDto {

    /** 题型名 */
    private String typeName;

    /** 题干 */
    private String stem;

    /** 选项：SINGLE / MULTI 必填 */
    private List<OptionDto> options;

    /** 客观题答案 */
    private String answer;

    /** 主观题参考答案 */
    private String referenceAnswer;

    /** 主观题评分标准 */
    private String rubric;

    /** 难度 1–5 */
    private Integer difficulty;

    /** 知识点 */
    private String knowledge;

    /** 默认分值 */
    private BigDecimal defaultScore;

    /** 解析 */
    private String analysis;
}

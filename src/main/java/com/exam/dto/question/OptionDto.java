package com.exam.dto.question;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Data;

/**
 * 题库 JSON 文件中的选项（docs/06 第 5 章）。
 * <p>
 * 选项中不含 {@code isCorrect}，正确答案统一由 {@code answer} 表达。
 */
@Data
@JsonPropertyOrder({"label", "content"})
public class OptionDto {

    /** 单个大写字母，从 A 开始连续递增 */
    private String label;

    /** 选项内容，1–1000 字符 */
    private String content;
}

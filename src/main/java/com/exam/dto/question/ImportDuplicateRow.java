package com.exam.dto.question;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 导入查重命中行（docs/06 7.1）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImportDuplicateRow {

    /** 行号 = questions 数组下标 + 1 */
    private int row;

    /** 题干 */
    private String stem;

    /** 已存在的题目 ID（与本文件内前序题目重复时为 null） */
    private Long existingQuestionId;

    /** 重复来源：EXISTING（题库已有）/ FILE（文件内重复） */
    private String source;

    public static ImportDuplicateRow of(int row, String stem, Long existingQuestionId, String source) {
        return new ImportDuplicateRow(row, stem, existingQuestionId, source);
    }
}

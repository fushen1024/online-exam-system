package com.exam.dto.question;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 导入校验错误行（docs/06 7.1）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImportErrorRow {

    /** 行号 = questions 数组下标 + 1 */
    private int row;

    /** 出错字段名 */
    private String field;

    /** 错误原因（中文） */
    private String reason;

    /** 题干前 30 字，便于定位 */
    private String stem;

    public static ImportErrorRow of(int row, String field, String reason, String stem) {
        return new ImportErrorRow(row, field, reason, stem);
    }
}

package com.exam.dto.clazz;

import lombok.Data;

/**
 * 导入失败行。
 */
@Data
public class ImportFailRow {

    /** CSV 行号（从 1 开始，含表头） */
    private int row;

    /** 该行学号，解析失败时可能为空 */
    private String studentNo;

    /** 失败原因 */
    private String reason;

    public static ImportFailRow of(int row, String studentNo, String reason) {
        ImportFailRow r = new ImportFailRow();
        r.setRow(row);
        r.setStudentNo(studentNo);
        r.setReason(reason);
        return r;
    }
}

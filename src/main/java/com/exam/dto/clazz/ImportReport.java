package com.exam.dto.clazz;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 批量导入学生名单报告。
 */
@Data
public class ImportReport {

    /** 有效数据行数（不含表头与空行） */
    private int total;

    /** 新建账号数 */
    private int createdCount;

    /** 账号已存在数 */
    private int existedCount;

    /** 成功加入班级数（含新建与已存在账号） */
    private int joinedCount;

    /** 已在班级中、本次跳过数 */
    private int skippedCount;

    /** 失败行数 */
    private int failedCount;

    /** 失败明细 */
    private List<ImportFailRow> failedRows = new ArrayList<>();

    public void addFail(int row, String studentNo, String reason) {
        this.failedRows.add(ImportFailRow.of(row, studentNo, reason));
        this.failedCount = this.failedRows.size();
    }
}

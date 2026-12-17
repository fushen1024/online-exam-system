package com.exam.dto.question;

import lombok.Data;

/**
 * 导入预览中的有效题目（docs/06 7.1）。
 */
@Data
public class ImportPreviewRow {

    private int row;
    private String typeName;
    private String stem;
    private String answer;
    private Integer difficulty;
    private Integer optionCount;

    public static ImportPreviewRow of(int row, String typeName, String stem,
                                      String answer, Integer difficulty, Integer optionCount) {
        ImportPreviewRow r = new ImportPreviewRow();
        r.setRow(row);
        r.setTypeName(typeName);
        r.setStem(stem);
        r.setAnswer(answer);
        r.setDifficulty(difficulty);
        r.setOptionCount(optionCount);
        return r;
    }
}

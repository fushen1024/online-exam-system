package com.exam.dto.question;

import lombok.Data;

/**
 * 导入涉及的题型及是否需要新建（docs/06 7.1）。
 */
@Data
public class ImportTypeItem {

    /** 题型名 */
    private String typeName;

    /** 该题型下的题目数量 */
    private int count;

    /** 本教师下是否已存在同名题型 */
    private boolean existing;

    /** 确认入库时是否需要新建该题型 */
    private boolean willCreate;

    /** 答案形态（来自内置题型 / questionTypes 声明 / 已有自定义题型） */
    private String answerForm;

    public static ImportTypeItem of(String typeName, int count, boolean existing,
                                    boolean willCreate, String answerForm) {
        ImportTypeItem item = new ImportTypeItem();
        item.setTypeName(typeName);
        item.setCount(count);
        item.setExisting(existing);
        item.setWillCreate(willCreate);
        item.setAnswerForm(answerForm);
        return item;
    }
}

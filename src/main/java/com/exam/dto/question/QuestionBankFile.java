package com.exam.dto.question;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 题库 JSON 文件整体结构（docs/06 第 1 章），导入与导出共用。
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({"schemaVersion", "exportedAt", "exportedBy", "questionTypes", "questions"})
public class QuestionBankFile {

    /** 固定 "1.0" */
    private String schemaVersion;

    /** ISO 8601 时间，导出时自动生成 */
    private String exportedAt;

    /** 导出人姓名 */
    private String exportedBy;

    /** 自定义题型定义（导出时只含自定义题型） */
    private List<QuestionTypeDto> questionTypes = new ArrayList<>();

    /** 题目列表 */
    private List<QuestionDto> questions = new ArrayList<>();
}

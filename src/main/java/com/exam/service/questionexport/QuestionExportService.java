package com.exam.service.questionexport;

import com.exam.dto.question.QuestionBankFile;

/**
 * 题库 JSON 导出服务（F-35，docs/06 第 9 章）。
 */
public interface QuestionExportService {

    /**
     * 构建导出文件。
     *
     * @param typeId        指定题型，逗号分隔（如 "1,2"），可为 null
     * @param questionId    单个题目 ID，可为 null
     * @param difficultyMin 难度下限，可为 null
     * @param difficultyMax 难度上限，可为 null
     * @param knowledge     知识点，可为 null
     * @param keyword       题干关键字，可为 null
     */
    QuestionBankFile buildExport(Long teacherId, String exporterName, String typeId, Long questionId,
                                 Integer difficultyMin, Integer difficultyMax,
                                 String knowledge, String keyword);

    /** 序列化为 JSON 文本（中文不转义、缩进美化） */
    String toJson(QuestionBankFile file);
}

package com.exam.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 作答记录（自动保存）。表 exam_answer。
 */
@Data
public class ExamAnswer {

    private Long id;
    private Long paperId;
    private Long paperQuestionId;
    /** 主观题作答内容 */
    private String answerText;
    /** 客观题作答，如 "A" / "A,C" / "T" */
    private String answerChoice;
    private LocalDateTime savedAt;
    private Integer updatedCount;
}

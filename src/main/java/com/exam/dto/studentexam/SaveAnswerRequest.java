package com.exam.dto.studentexam;

import lombok.Data;

/**
 * 保存答案请求（docs/03 5.4）。
 */
@Data
public class SaveAnswerRequest {

    private Long paperQuestionId;
    /** 客观题作答，如 "A" / "A,C" / "T" */
    private String answerChoice;
    /** 主观题作答文本 */
    private String answerText;
}

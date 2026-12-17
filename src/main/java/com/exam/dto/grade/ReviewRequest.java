package com.exam.dto.grade;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 教师复核 / 修改分数请求（POST /teacher/grade/review）。
 */
@Data
public class ReviewRequest {

    /** 试卷题目 ID */
    private Long paperQuestionId;

    /** 最终得分，范围 [0, 本题满分] */
    private BigDecimal gotScore;

    /** 教师评语，可为空 */
    private String comment;
}

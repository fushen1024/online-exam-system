package com.exam.dto.studentexam;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 学生端试卷内容（docs/03 5.3）。
 * <p>
 * 题目列表不含任何答案类字段。
 */
@Data
public class PaperVO {

    private Long paperId;
    private String paperNo;
    private Long examId;
    private String examTitle;
    private String status;
    private LocalDateTime startedAt;
    private LocalDateTime deadlineAt;
    /** 服务端当前时间，用于校正前端时钟 */
    private LocalDateTime serverNow;
    /** 卷面总分（各题分值之和，保留一位小数） */
    private BigDecimal totalScore;
    private List<PaperQuestionVO> questions = new ArrayList<>();

    public int getQuestionCount() {
        return questions.size();
    }
}

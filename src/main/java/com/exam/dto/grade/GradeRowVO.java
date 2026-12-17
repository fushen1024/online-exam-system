package com.exam.dto.grade;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 教师成绩列表行（F-84）：学号、姓名、客观分、主观分、总分、切屏次数。
 */
@Data
public class GradeRowVO {

    private Long paperId;
    private Long examId;
    private Long studentId;
    private String studentNo;
    private String realName;
    private String paperNo;

    private BigDecimal objectiveScore;
    private BigDecimal subjectiveScore;
    private BigDecimal totalScore;
    private BigDecimal fullScore;

    /** NONE / PENDING / DONE / PARTIAL_FAILED */
    private String llmStatus;
    private Integer teacherReviewed;

    private Integer switchCount;
    private String submitType;
    private LocalDateTime submittedAt;

    /** 主观题总数 */
    private Integer subjectiveCount;
    /** 未批改（got_score 为 NULL）的主观题数 */
    private Integer ungradedCount;

    /** 列表展示用：是否需要人工批改 */
    public boolean isNeedManualGrade() {
        return ungradedCount != null && ungradedCount > 0;
    }
}

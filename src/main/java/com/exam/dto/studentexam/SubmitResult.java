package com.exam.dto.studentexam;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 交卷结果（docs/03 5.5）。
 * <pre>
 * {"submitType":"MANUAL","objectiveScore":45,"submittedAt":"…"}
 * </pre>
 * 幂等：已交卷则直接返回原结果。
 */
@Data
public class SubmitResult {

    private Long paperId;
    private String paperNo;
    private String status;
    private String statusLabel;
    private String submitType;
    private String submitTypeLabel;
    private LocalDateTime submittedAt;
    /** 客观题得分（由 PaperGradeService.gradeOnSubmit 返回；成绩未发布时学生端不展示） */
    private BigDecimal objectiveScore;
    /** 本次请求是否真正生效（false 表示已被其他路径提交，返回的是已有结果） */
    private boolean newlySubmitted;
    /** 是否应跳转结果页 */
    private boolean finished;
}

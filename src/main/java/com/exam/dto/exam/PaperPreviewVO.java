package com.exam.dto.exam;

import com.exam.entity.ExamPaperQuestion;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 样卷预览结果（F-64、docs/04 第 9 章）。
 * <p>
 * 使用与正式组卷相同的算法，但 {@code studentId} 传 0，<b>不写库</b>，不消耗任何状态。
 */
@Data
public class PaperPreviewVO {

    private Long ruleId;
    private String ruleName;

    /** 样卷总分 */
    private BigDecimal totalScore;

    /** 样卷题目数 */
    private int questionCount;

    /** 快照题目（已按 sortOrder 排序，字段取值与正式组卷一致） */
    private List<ExamPaperQuestion> questions = new ArrayList<>();
}

package com.exam.dto.grade;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 复核界面逐题展示（docs/07 7.1）。
 * <p>
 * 含完整快照（题干 / 参考答案 / 评分标准 / 满分）、学生作答、模型建议分与最终分。
 */
@Data
public class GradeQuestionVO {

    private Long paperQuestionId;
    private Integer sortOrder;
    private String typeName;
    /** SINGLE / MULTI / JUDGE / TEXT */
    private String answerForm;

    private String stem;
    /** 选项快照 JSON */
    private String optionsSnapshot;
    private String answerSnapshot;
    private String referenceSnapshot;
    private String rubricSnapshot;
    private String analysisSnapshot;
    /** 本题满分 */
    private BigDecimal score;

    /** 学生作答（客观题） */
    private String answerChoice;
    /** 学生作答（主观题） */
    private String answerText;

    /** 客观题判分结果 */
    private Integer isCorrect;
    /** 模型建议分（永不覆盖） */
    private BigDecimal aiScore;
    /** 模型评语（永不覆盖） */
    private String aiComment;
    /** 最终得分 */
    private BigDecimal gotScore;
    private String teacherComment;
    private Integer teacherReviewed;

    /** 是否主观题 */
    public boolean isSubjective() {
        return "TEXT".equals(answerForm);
    }

    /** 是否待人工批改（主观题且尚无最终分） */
    public boolean isPending() {
        return isSubjective() && gotScore == null;
    }

    /** 复核输入框默认值：优先最终分，其次模型建议分 */
    public BigDecimal getDefaultScore() {
        return gotScore != null ? gotScore : aiScore;
    }

    /** 教师评语输入框默认值：优先教师评语，其次模型评语 */
    public String getDefaultComment() {
        return teacherComment != null && !teacherComment.isBlank() ? teacherComment : aiComment;
    }
}

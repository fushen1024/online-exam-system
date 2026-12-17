package com.exam.dto.studentexam;

import com.exam.dto.exam.OptionSnapshotDto;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 学生端试卷题目（docs/03 5.3）。
 * <p>
 * <b>安全红线</b>：本 DTO 不含 {@code answerSnapshot} / {@code referenceSnapshot} /
 * {@code rubricSnapshot} / {@code analysisSnapshot}，数据来源必须是
 * {@code ExamPaperQuestionMapper.selectForStudent}。
 */
@Data
public class PaperQuestionVO {

    private Long paperQuestionId;
    private Integer sortOrder;
    private String typeName;
    /** SINGLE / MULTI / JUDGE / TEXT */
    private String answerForm;
    private String stem;
    private BigDecimal score;
    /** 选项（判断题与主观题为空） */
    private List<OptionSnapshotDto> options = new ArrayList<>();
    /** 已保存作答：客观题为选项串（如 "A" / "A,C"），主观题为文本 */
    private String savedAnswer;
    /** 客观题已保存选项（前端直接回填） */
    private String answerChoice;
    /** 主观题已保存文本 */
    private String answerText;
}

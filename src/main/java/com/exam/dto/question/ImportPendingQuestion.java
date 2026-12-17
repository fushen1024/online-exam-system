package com.exam.dto.question;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 导入预览缓存中待入库的题目（已通过全部校验、已规范化）。
 * <p>
 * 仅在服务端内存缓存中流转，不直接对外暴露。
 */
@Data
public class ImportPendingQuestion {

    /** 行号 = questions 数组下标 + 1 */
    private int row;

    /** 题型名（用于确认入库时匹配或创建题型） */
    private String typeName;

    private String stem;
    private String stemHash;

    /** 规范化后的答案：客观题有值，主观题为 null */
    private String answer;

    private String referenceAnswer;
    private String rubric;
    private String analysis;
    private Integer difficulty;
    private String knowledge;
    private BigDecimal defaultScore;

    /** 选项（已按 answer 回填 isCorrect） */
    private List<OptionItem> options = new ArrayList<>();
}

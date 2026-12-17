package com.exam.service.llm;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 模型返回解析结果（未做分数校验，校验由业务层完成）。
 */
@Data
public class LlmParsedResult {

    /** 模型给出的原始分数 */
    private BigDecimal score;
    /** 模型评语，可能为 null */
    private String comment;

    public static LlmParsedResult of(BigDecimal score, String comment) {
        LlmParsedResult r = new LlmParsedResult();
        r.setScore(score);
        r.setComment(comment);
        return r;
    }
}

package com.exam.dto.llm;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 批量批改结果（docs/07 6.2）。
 * <pre>
 * {"total":40,"success":37,"failed":3,"model":"gpt-4o-mini",
 *  "tokenUsage":{"prompt":24810,"completion":4120,"total":28930},
 *  "failedList":[{"paperQuestionId":881,"studentNo":"2023005","reason":"接口超时（30s）"}]}
 * </pre>
 */
@Data
public class LlmBatchResult {

    /** 本次实际批改的题目数 */
    private int total;
    private int success;
    private int failed;
    /** 请求模型名 */
    private String model;
    private LlmTokenUsage tokenUsage = new LlmTokenUsage();
    private List<LlmFailedItem> failedList = new ArrayList<>();
    /** 因模型已批过 / 教师已复核而跳过的题目数 */
    private int skipped;
}

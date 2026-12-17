package com.exam.dto.llm;

import lombok.Data;

/**
 * 连通性自检结果（POST /admin/llm/test）。
 * <pre>
 * {"ok":true,"model":"gpt-4o-mini","actualModel":"gpt-4o-mini-2024-07-18","costMs":1203,"totalTokens":12}
 * </pre>
 */
@Data
public class LlmTestResult {

    private boolean ok;
    /** 请求模型名（llm_config.model） */
    private String model;
    /** 响应中的实际模型名（版本化快照名） */
    private String actualModel;
    private long costMs;
    private int totalTokens;
    /** 失败原因（成功时为空） */
    private String message;

    public static LlmTestResult success(String model, String actualModel, long costMs, int totalTokens) {
        LlmTestResult r = new LlmTestResult();
        r.setOk(true);
        r.setModel(model);
        r.setActualModel(actualModel);
        r.setCostMs(costMs);
        r.setTotalTokens(totalTokens);
        return r;
    }

    public static LlmTestResult fail(String model, String message) {
        LlmTestResult r = new LlmTestResult();
        r.setOk(false);
        r.setModel(model);
        r.setMessage(message);
        return r;
    }
}

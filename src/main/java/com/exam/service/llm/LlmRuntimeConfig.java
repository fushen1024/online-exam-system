package com.exam.service.llm;

import lombok.Data;

/**
 * 大模型运行时配置快照（解密后的 Key 仅在内存中流转，<b>禁止打印</b>）。
 */
@Data
public class LlmRuntimeConfig {

    private String provider;
    private String baseUrl;
    /** 明文 API Key，禁止日志输出与回显 */
    private String apiKey;
    private String model;
    private double temperature;
    private int maxTokens;
    private int timeoutSeconds;
    private int maxConcurrency;

    /** 日志安全：屏蔽 Key */
    @Override
    public String toString() {
        return "LlmRuntimeConfig{provider='" + provider + "', baseUrl='" + baseUrl
                + "', model='" + model + "', temperature=" + temperature
                + ", maxTokens=" + maxTokens + ", timeoutSeconds=" + timeoutSeconds
                + ", maxConcurrency=" + maxConcurrency + ", apiKey=***}";
    }
}

package com.exam.dto.llm;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 保存大模型配置请求（POST /admin/llm/save）。
 * <p>
 * {@code apiKey} 为空表示不修改已保存的 Key。
 */
@Data
public class LlmConfigSaveRequest {

    private String provider;
    private String baseUrl;
    /** 明文 API Key，仅用于加密入库，不会被回显或记录日志 */
    private String apiKey;
    private String model;
    private BigDecimal temperature;
    private Integer maxTokens;
    private Integer timeoutSeconds;
    private Integer maxConcurrency;
    private Integer enabled;
}

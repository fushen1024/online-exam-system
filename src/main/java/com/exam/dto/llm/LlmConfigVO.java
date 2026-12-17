package com.exam.dto.llm;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 大模型配置展示对象（管理端）。
 * <p>
 * 只回显掩码后的 API Key（如 {@code sk-****abcd}），绝不回显明文或密文。
 */
@Data
public class LlmConfigVO {

    private Long id;
    private String provider;
    private String baseUrl;
    /** 掩码后的 Key，未配置时为空串 */
    private String apiKeyMasked;
    /** 是否已配置 Key */
    private boolean hasKey;
    private String model;
    private BigDecimal temperature;
    private Integer maxTokens;
    private Integer timeoutSeconds;
    private Integer maxConcurrency;
    private Integer enabled;
}

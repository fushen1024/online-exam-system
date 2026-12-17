package com.exam.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 大模型配置。表 llm_config。
 * <p>
 * API Key 以 AES 加密存储于 apiKeyCipher，禁止明文与硬编码。
 * 换模型只改 model 字段，无需改代码。
 */
@Data
public class LlmConfig {

    private Long id;
    /** 厂商标识，默认 dmxapi */
    private String provider;
    /** 接口地址，如 https://www.dmxapi.com/v1 */
    private String baseUrl;
    /** AES 加密后的 API Key */
    private String apiKeyCipher;
    private String model;
    private BigDecimal temperature;
    private Integer maxTokens;
    private Integer timeoutSeconds;
    /** 并发上限 */
    private Integer maxConcurrency;
    private Integer enabled;
    private LocalDateTime updatedAt;

    public boolean isActive() {
        return enabled != null && enabled == 1;
    }
}

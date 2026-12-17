package com.exam.service.llm;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 大模型请求（docs/07 2.1）。
 * <p>
 * Base URL 与 API Key 不在请求中，由 {@link LlmClient} 实现从
 * {@link LlmConfigService} 读取，换厂商只需新增实现类。
 */
@Data
public class LlmRequest {

    private List<LlmMessage> messages = new ArrayList<>();
    /** 模型名（llm_config.model） */
    private String model;
    private double temperature;
    private int maxTokens;
    /** 读取超时（秒） */
    private int timeoutSeconds;

    public LlmRequest addMessage(String role, String content) {
        messages.add(new LlmMessage(role, content));
        return this;
    }
}

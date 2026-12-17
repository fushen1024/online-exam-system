package com.exam.service.llm;

/**
 * 大模型调用契约（docs/07 2.1）。
 * <p>
 * 实现类：{@link DmxApiLlmClient}（生产，profile 非 mock-llm）、
 * {@link MockLlmClient}（开发 / 离线演示，profile = mock-llm）。
 * 换厂商只需新增实现类，业务层不动。
 */
public interface LlmClient {

    /**
     * @param request 消息列表 + 模型参数
     * @return 模型返回内容与用量
     * @throws LlmException 调用失败（鉴权 / 限流 / 超时 / 非 2xx / 返回格式错误）
     */
    LlmResponse chat(LlmRequest request) throws LlmException;
}

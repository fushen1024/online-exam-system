package com.exam.service.llm;

import com.exam.dto.llm.LlmConfigSaveRequest;
import com.exam.dto.llm.LlmConfigVO;

/**
 * 大模型配置服务（docs/07 3）。
 * <p>
 * API Key 以 AES 密文存 {@code llm_config.api_key_cipher}，页面只回显掩码；
 * 未配置或 {@code enabled = 0} 时，批改接口直接返回 400，不发起任何外部请求。
 */
public interface LlmConfigService {

    /** 管理页展示用配置（Key 已掩码）；无记录时返回带默认值的空配置 */
    LlmConfigVO getConfigForPage();

    /** 是否可用（有配置、已启用、Key 非空） */
    boolean isAvailable();

    /** 批改用：不可用（无配置 / 未启用 / 无 Key）时抛 400「未配置大模型服务」 */
    LlmRuntimeConfig requireActive();

    /** 调用用：只要求已保存 Key，不要求 enabled（管理端「测试连接」使用） */
    LlmRuntimeConfig requireForTest();

    /** 保存配置（apiKey 为空表示不修改已保存的 Key） */
    LlmConfigVO save(LlmConfigSaveRequest request);

    /** 重试次数，取 sys_config.llm.retry_times，默认 2 */
    int getRetryTimes();
}

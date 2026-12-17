package com.exam.mapper;

import com.exam.entity.LlmConfig;
import org.apache.ibatis.annotations.Param;

/**
 * 大模型配置 Mapper（M5 归属）。表 llm_config。
 * <p>
 * 配置为单行表：{@link #selectCurrent()} 取第一行；
 * API Key 只以 AES 密文形式落库（{@code api_key_cipher}），禁止明文。
 */
public interface LlmConfigMapper {

    /** 当前配置（单行表，取 id 最小的一行），无记录返回 null */
    LlmConfig selectCurrent();

    LlmConfig selectById(@Param("id") Long id);

    int insert(LlmConfig config);

    /** 更新配置（不含 api_key_cipher，Key 单独更新） */
    int update(LlmConfig config);

    /** 单独更新加密后的 API Key */
    int updateApiKey(@Param("id") Long id, @Param("apiKeyCipher") String apiKeyCipher);

    /**
     * 读取系统参数（仅用于大模型重试次数 {@code llm.retry_times}）。
     * <p>
     * sys_config 表归属 M1，此处只做只读查询，避免跨模块直接依赖 M1 的 Mapper。
     */
    String selectSysConfigValue(@Param("cfgKey") String cfgKey);
}

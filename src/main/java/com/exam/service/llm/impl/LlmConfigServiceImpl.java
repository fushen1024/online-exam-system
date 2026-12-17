package com.exam.service.llm.impl;

import com.exam.common.BizException;
import com.exam.config.AppProperties;
import com.exam.dto.llm.LlmConfigSaveRequest;
import com.exam.dto.llm.LlmConfigVO;
import com.exam.entity.LlmConfig;
import com.exam.mapper.LlmConfigMapper;
import com.exam.service.llm.LlmConfigService;
import com.exam.service.llm.LlmRuntimeConfig;
import com.exam.util.AesUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * 大模型配置服务实现。
 * <p>
 * 安全约束：API Key 只以 {@link AesUtil#encrypt} 加密后落库，
 * 页面回显掩码，日志中不打印明文与密文。
 */
@Service
public class LlmConfigServiceImpl implements LlmConfigService {

    private static final Logger log = LoggerFactory.getLogger(LlmConfigServiceImpl.class);

    private static final String DEFAULT_PROVIDER = "dmxapi";
    private static final String DEFAULT_BASE_URL = "https://www.dmxapi.com/v1";
    private static final String DEFAULT_MODEL = "gpt-4o-mini";
    private static final BigDecimal DEFAULT_TEMPERATURE = new BigDecimal("0.20");
    private static final int DEFAULT_MAX_TOKENS = 800;
    private static final int DEFAULT_TIMEOUT = 30;
    private static final int DEFAULT_CONCURRENCY = 3;
    private static final int DEFAULT_RETRY_TIMES = 2;

    private static final String KEY_RETRY_TIMES = "llm.retry_times";

    private final LlmConfigMapper llmConfigMapper;
    private final AppProperties appProperties;

    @Autowired
    public LlmConfigServiceImpl(LlmConfigMapper llmConfigMapper, AppProperties appProperties) {
        this.llmConfigMapper = llmConfigMapper;
        this.appProperties = appProperties;
    }

    // ================= 查询 =================

    @Override
    public LlmConfigVO getConfigForPage() {
        LlmConfig raw = llmConfigMapper.selectCurrent();
        LlmConfigVO vo = new LlmConfigVO();
        if (raw == null) {
            vo.setProvider(DEFAULT_PROVIDER);
            vo.setBaseUrl(DEFAULT_BASE_URL);
            vo.setModel(DEFAULT_MODEL);
            vo.setTemperature(DEFAULT_TEMPERATURE);
            vo.setMaxTokens(DEFAULT_MAX_TOKENS);
            vo.setTimeoutSeconds(DEFAULT_TIMEOUT);
            vo.setMaxConcurrency(DEFAULT_CONCURRENCY);
            vo.setEnabled(0);
            vo.setApiKeyMasked("");
            vo.setHasKey(false);
            return vo;
        }
        vo.setId(raw.getId());
        vo.setProvider(raw.getProvider());
        vo.setBaseUrl(raw.getBaseUrl());
        vo.setModel(raw.getModel());
        vo.setTemperature(raw.getTemperature());
        vo.setMaxTokens(raw.getMaxTokens());
        vo.setTimeoutSeconds(raw.getTimeoutSeconds());
        vo.setMaxConcurrency(raw.getMaxConcurrency());
        vo.setEnabled(raw.getEnabled() == null ? 0 : raw.getEnabled());

        String plain = decryptQuietly(raw.getApiKeyCipher());
        vo.setHasKey(plain != null && !plain.isBlank());
        vo.setApiKeyMasked(vo.isHasKey() ? AesUtil.mask(plain) : "");
        return vo;
    }

    @Override
    public boolean isAvailable() {
        LlmConfig raw = llmConfigMapper.selectCurrent();
        if (raw == null || !raw.isActive()) {
            return false;
        }
        String plain = decryptQuietly(raw.getApiKeyCipher());
        return plain != null && !plain.isBlank();
    }

    @Override
    public LlmRuntimeConfig requireActive() {
        LlmConfig raw = llmConfigMapper.selectCurrent();
        if (raw == null || !raw.isActive()) {
            throw BizException.badRequest("未配置大模型服务");
        }
        LlmRuntimeConfig config = toRuntime(raw);
        if (config.getApiKey() == null || config.getApiKey().isBlank()) {
            throw BizException.badRequest("未配置大模型服务");
        }
        return config;
    }

    @Override
    public LlmRuntimeConfig requireForTest() {
        LlmConfig raw = llmConfigMapper.selectCurrent();
        if (raw == null) {
            throw BizException.badRequest("尚未保存大模型配置");
        }
        LlmRuntimeConfig config = toRuntime(raw);
        if (config.getApiKey() == null || config.getApiKey().isBlank()) {
            throw BizException.badRequest("尚未配置 API Key，请先填写并保存");
        }
        return config;
    }

    // ================= 保存 =================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LlmConfigVO save(LlmConfigSaveRequest request) {
        if (request == null) {
            throw BizException.badRequest("请填写配置信息");
        }

        String provider = trimOrDefault(request.getProvider(), DEFAULT_PROVIDER);
        if (provider.length() > 30) {
            throw BizException.badRequest("厂商标识不能超过 30 个字符");
        }

        String baseUrl = request.getBaseUrl() == null ? "" : request.getBaseUrl().trim();
        while (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        if (baseUrl.isEmpty()) {
            throw BizException.badRequest("接口地址不能为空");
        }
        if (!baseUrl.startsWith("http://") && !baseUrl.startsWith("https://")) {
            throw BizException.badRequest("接口地址必须以 http:// 或 https:// 开头");
        }
        if (baseUrl.length() > 255) {
            throw BizException.badRequest("接口地址不能超过 255 个字符");
        }

        String model = request.getModel() == null ? "" : request.getModel().trim();
        if (model.isEmpty()) {
            throw BizException.badRequest("模型名不能为空");
        }
        if (model.length() > 80) {
            throw BizException.badRequest("模型名不能超过 80 个字符");
        }

        BigDecimal temperature = request.getTemperature() == null
                ? DEFAULT_TEMPERATURE : request.getTemperature();
        if (temperature.compareTo(BigDecimal.ZERO) < 0
                || temperature.compareTo(new BigDecimal("2")) > 0) {
            throw BizException.badRequest("temperature 必须在 0 ~ 2 之间");
        }

        int maxTokens = request.getMaxTokens() == null ? DEFAULT_MAX_TOKENS : request.getMaxTokens();
        if (maxTokens < 1 || maxTokens > 8000) {
            throw BizException.badRequest("max_tokens 必须在 1 ~ 8000 之间");
        }

        int timeout = request.getTimeoutSeconds() == null ? DEFAULT_TIMEOUT : request.getTimeoutSeconds();
        if (timeout < 5 || timeout > 300) {
            throw BizException.badRequest("超时时间必须在 5 ~ 300 秒之间");
        }

        int concurrency = request.getMaxConcurrency() == null
                ? DEFAULT_CONCURRENCY : request.getMaxConcurrency();
        if (concurrency < 1 || concurrency > 10) {
            throw BizException.badRequest("并发上限必须在 1 ~ 10 之间");
        }

        int enabled = request.getEnabled() != null && request.getEnabled() == 1 ? 1 : 0;

        LlmConfig existing = llmConfigMapper.selectCurrent();
        String newKey = request.getApiKey() == null ? "" : request.getApiKey().trim();
        if (newKey.length() > 200) {
            throw BizException.badRequest("API Key 长度不合法");
        }

        boolean hasKey = !newKey.isEmpty()
                || (existing != null && isNotBlank(decryptQuietly(existing.getApiKeyCipher())));
        if (enabled == 1 && !hasKey) {
            throw BizException.badRequest("启用前请先填写 API Key");
        }

        if (existing == null) {
            LlmConfig config = new LlmConfig();
            config.setProvider(provider);
            config.setBaseUrl(baseUrl);
            config.setModel(model);
            config.setTemperature(temperature);
            config.setMaxTokens(maxTokens);
            config.setTimeoutSeconds(timeout);
            config.setMaxConcurrency(concurrency);
            config.setEnabled(enabled);
            config.setApiKeyCipher(newKey.isEmpty() ? "" : AesUtil.encrypt(newKey, appProperties.getAesKey()));
            llmConfigMapper.insert(config);
            log.info("已创建大模型配置 provider={} model={} enabled={}", provider, model, enabled);
        } else {
            LlmConfig config = new LlmConfig();
            config.setId(existing.getId());
            config.setProvider(provider);
            config.setBaseUrl(baseUrl);
            config.setModel(model);
            config.setTemperature(temperature);
            config.setMaxTokens(maxTokens);
            config.setTimeoutSeconds(timeout);
            config.setMaxConcurrency(concurrency);
            config.setEnabled(enabled);
            llmConfigMapper.update(config);
            if (!newKey.isEmpty()) {
                llmConfigMapper.updateApiKey(existing.getId(),
                        AesUtil.encrypt(newKey, appProperties.getAesKey()));
            }
            log.info("已更新大模型配置 provider={} model={} enabled={} keyUpdated={}",
                    provider, model, enabled, !newKey.isEmpty());
        }
        return getConfigForPage();
    }

    // ================= 其他 =================

    @Override
    public int getRetryTimes() {
        try {
            String value = llmConfigMapper.selectSysConfigValue(KEY_RETRY_TIMES);
            if (value == null || value.isBlank()) {
                return DEFAULT_RETRY_TIMES;
            }
            int times = Integer.parseInt(value.trim());
            if (times < 0) {
                return 0;
            }
            return Math.min(times, 5);
        } catch (Exception e) {
            log.warn("读取 {} 失败，使用默认值 {}", KEY_RETRY_TIMES, DEFAULT_RETRY_TIMES);
            return DEFAULT_RETRY_TIMES;
        }
    }

    // ================= 内部工具 =================

    private LlmRuntimeConfig toRuntime(LlmConfig raw) {
        LlmRuntimeConfig config = new LlmRuntimeConfig();
        config.setProvider(raw.getProvider());
        config.setBaseUrl(raw.getBaseUrl() == null ? "" : raw.getBaseUrl().trim());
        config.setModel(raw.getModel());
        config.setTemperature(raw.getTemperature() == null
                ? DEFAULT_TEMPERATURE.doubleValue() : raw.getTemperature().doubleValue());
        config.setMaxTokens(raw.getMaxTokens() == null ? DEFAULT_MAX_TOKENS : raw.getMaxTokens());
        config.setTimeoutSeconds(raw.getTimeoutSeconds() == null ? DEFAULT_TIMEOUT : raw.getTimeoutSeconds());
        config.setMaxConcurrency(raw.getMaxConcurrency() == null
                ? DEFAULT_CONCURRENCY : Math.max(1, raw.getMaxConcurrency()));
        config.setApiKey(decryptQuietly(raw.getApiKeyCipher()));
        return config;
    }

    /** 解密失败时返回 null（不抛异常，避免把密文细节暴露到前端） */
    private String decryptQuietly(String cipher) {
        if (cipher == null || cipher.isBlank()) {
            return null;
        }
        try {
            return AesUtil.decrypt(cipher, appProperties.getAesKey());
        } catch (Exception e) {
            log.error("大模型 API Key 解密失败，请检查 llm.aes.key 配置是否与保存时一致");
            return null;
        }
    }

    private static boolean isNotBlank(String s) {
        return s != null && !s.isBlank();
    }

    private static String trimOrDefault(String value, String defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return value.trim();
    }
}

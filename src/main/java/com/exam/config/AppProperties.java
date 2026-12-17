package com.exam.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 全局应用配置（来自 jdbc.properties / 环境变量）。
 */
@Component
public class AppProperties {

    /** 文件存储根目录，必须在 Web 应用目录之外 */
    @Value("${storage.root}")
    private String storageRoot;

    /** 大模型 API Key 的 AES 密钥（16 字节） */
    @Value("${llm.aes.key}")
    private String aesKey;

    /** 管理员初始密码（首次启动创建管理员账号时使用） */
    @Value("${admin.init.password}")
    private String adminInitPassword;

    public String getStorageRoot() {
        return storageRoot;
    }

    public void setStorageRoot(String storageRoot) {
        this.storageRoot = storageRoot;
    }

    public String getAesKey() {
        return aesKey;
    }

    public void setAesKey(String aesKey) {
        this.aesKey = aesKey;
    }

    public String getAdminInitPassword() {
        return adminInitPassword;
    }

    public void setAdminInitPassword(String adminInitPassword) {
        this.adminInitPassword = adminInitPassword;
    }
}

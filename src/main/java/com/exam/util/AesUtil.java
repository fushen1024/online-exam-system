package com.exam.util;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * AES-128 加解密，用于大模型 API Key 的加密存储。
 * <p>
 * 密钥来自配置项 {@code llm.aes.key}（16 字节），生产环境应由环境变量注入。
 */
public final class AesUtil {

    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/ECB/PKCS5Padding";

    private AesUtil() {
    }

    /** 加密，返回 Base64 字符串；明文为空时返回空串 */
    public static String encrypt(String plain, String key) {
        if (plain == null || plain.isEmpty()) {
            return "";
        }
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, buildKey(key));
            byte[] encrypted = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encrypted);
        } catch (Exception e) {
            throw new IllegalStateException("API Key 加密失败", e);
        }
    }

    /** 解密；密文为空时返回空串 */
    public static String decrypt(String cipherText, String key) {
        if (cipherText == null || cipherText.isEmpty()) {
            return "";
        }
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, buildKey(key));
            byte[] decrypted = cipher.doFinal(Base64.getDecoder().decode(cipherText));
            return new String(decrypted, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("API Key 解密失败", e);
        }
    }

    /** 掩码显示：sk-****abcd */
    public static String mask(String plain) {
        if (plain == null || plain.isEmpty()) {
            return "";
        }
        int len = plain.length();
        if (len <= 8) {
            return "****";
        }
        return plain.substring(0, 3) + "****" + plain.substring(len - 4);
    }

    private static SecretKeySpec buildKey(String key) {
        if (key == null || key.isEmpty()) {
            throw new IllegalArgumentException("未配置 AES 密钥（llm.aes.key）");
        }
        int len = key.getBytes(StandardCharsets.UTF_8).length;
        if (len != 16 && len != 24 && len != 32) {
            throw new IllegalArgumentException(
                    "AES 密钥长度必须为 16/24/32 字节（当前 " + len + " 字节），请检查配置项 llm.aes.key");
        }
        return new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), ALGORITHM);
    }
}

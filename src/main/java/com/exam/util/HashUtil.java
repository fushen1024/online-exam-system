package com.exam.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * 题干规范化与 MD5 哈希（查重用，见 docs/06 8.6）。
 * <p>
 * 规范化步骤：去除所有空白字符 → 去除所有标点符号（中英文）→ 英文字母转小写 → MD5。
 */
public final class HashUtil {

    private HashUtil() {
    }

    /** 题干规范化 */
    public static String normalizeStem(String stem) {
        if (stem == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(stem.length());
        for (int i = 0; i < stem.length(); i++) {
            char c = stem.charAt(i);
            if (Character.isWhitespace(c) || c == '\u3000') {
                continue;
            }
            if (isPunctuation(c)) {
                continue;
            }
            sb.append(Character.toLowerCase(c));
        }
        return sb.toString();
    }

    /** 计算题干哈希 */
    public static String stemHash(String stem) {
        return md5(normalizeStem(stem));
    }

    public static String md5(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(text == null ? new byte[0] : text.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(32);
            for (byte b : digest) {
                String s = Integer.toHexString(b & 0xFF);
                if (s.length() == 1) {
                    hex.append('0');
                }
                hex.append(s);
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("MD5 不可用", e);
        }
    }

    /** 是否为标点符号（中英文） */
    private static boolean isPunctuation(char c) {
        int type = Character.getType(c);
        if (type == Character.CONNECTOR_PUNCTUATION
                || type == Character.DASH_PUNCTUATION
                || type == Character.START_PUNCTUATION
                || type == Character.END_PUNCTUATION
                || type == Character.INITIAL_QUOTE_PUNCTUATION
                || type == Character.FINAL_QUOTE_PUNCTUATION
                || type == Character.OTHER_PUNCTUATION) {
            return true;
        }
        // 常见符号兜底
        return "\\p{Punct}".indexOf(c) >= 0;
    }
}

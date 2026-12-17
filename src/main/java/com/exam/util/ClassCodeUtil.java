package com.exam.util;

import com.exam.common.Constants;

import java.security.SecureRandom;

/**
 * 班级码生成：6 位，数字 + 大写字母，去除易混淆字符（0/O/1/I/L）。
 */
public final class ClassCodeUtil {

    private static final SecureRandom RANDOM = new SecureRandom();

    private ClassCodeUtil() {
    }

    public static String generate() {
        String chars = Constants.CLASS_CODE_CHARS;
        StringBuilder sb = new StringBuilder(Constants.CLASS_CODE_LENGTH);
        for (int i = 0; i < Constants.CLASS_CODE_LENGTH; i++) {
            sb.append(chars.charAt(RANDOM.nextInt(chars.length())));
        }
        return sb.toString();
    }
}

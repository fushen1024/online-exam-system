package com.exam.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * 日期时间工具。前端统一使用 {@code yyyy-MM-dd HH:mm} 或 {@code yyyy-MM-dd HH:mm:ss}。
 */
public final class DateUtil {

    private DateUtil() {
    }

    public static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    public static final DateTimeFormatter DATETIME_MIN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter COMPACT = DateTimeFormatter.ofPattern("yyyyMMdd");

    public static String format(LocalDateTime time) {
        return time == null ? "" : time.format(DATETIME);
    }

    public static String formatMin(LocalDateTime time) {
        return time == null ? "" : time.format(DATETIME_MIN);
    }

    public static String formatDate(LocalDateTime time) {
        return time == null ? "" : time.format(DATE);
    }

    /**
     * 宽松解析：支持 yyyy-MM-dd HH:mm:ss / yyyy-MM-dd HH:mm / yyyy-MM-ddTHH:mm / yyyy-MM-dd。
     * 解析失败返回 null。
     */
    public static LocalDateTime parse(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String v = text.trim().replace('T', ' ');
        List<DateTimeFormatter> formatters = List.of(DATETIME, DATETIME_MIN);
        for (DateTimeFormatter f : formatters) {
            try {
                return LocalDateTime.parse(v, f);
            } catch (DateTimeParseException ignored) {
                // 继续尝试下一个格式
            }
        }
        try {
            return java.time.LocalDate.parse(v, DATE).atStartOfDay();
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** 解析失败抛业务异常 */
    public static LocalDateTime parseOrThrow(String text, String fieldLabel) {
        LocalDateTime parsed = parse(text);
        if (parsed == null) {
            throw new IllegalArgumentException(fieldLabel + "格式错误，应为 yyyy-MM-dd HH:mm");
        }
        return parsed;
    }

    /** 生成试卷编号前缀，如 E20261214 */
    public static String examNoPrefix(LocalDateTime time) {
        return "E" + time.format(COMPACT);
    }
}

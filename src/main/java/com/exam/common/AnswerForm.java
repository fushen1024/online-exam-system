package com.exam.common;

/**
 * 答案形态：决定该题型能否自动批改（见 docs/01 3.4）。
 */
public final class AnswerForm {

    private AnswerForm() {
    }

    /** 单选：选项中恰有一个正确 */
    public static final String SINGLE = "SINGLE";
    /** 多选：多个正确，按全对得分 */
    public static final String MULTI = "MULTI";
    /** 判断：答案为 对 / 错 */
    public static final String JUDGE = "JUDGE";
    /** 文本：主观题，走大模型批改 + 教师复核 */
    public static final String TEXT = "TEXT";

    public static boolean isValid(String form) {
        return SINGLE.equals(form) || MULTI.equals(form) || JUDGE.equals(form) || TEXT.equals(form);
    }

    /** 是否可自动批改 */
    public static boolean autoGradable(String form) {
        return SINGLE.equals(form) || MULTI.equals(form) || JUDGE.equals(form);
    }

    public static boolean isObjective(String form) {
        return autoGradable(form);
    }

    /** 判断题答案规范化：接受 T/F/true/false/对/错/正确/错误 */
    public static String normalizeJudge(String raw) {
        if (raw == null) {
            return null;
        }
        String v = raw.trim();
        if (v.isEmpty()) {
            return null;
        }
        switch (v.toUpperCase()) {
            case "T":
            case "TRUE":
            case "对":
            case "正确":
            case "是":
            case "Y":
            case "YES":
            case "1":
                return "T";
            case "F":
            case "FALSE":
            case "错":
            case "错误":
            case "否":
            case "N":
            case "NO":
            case "0":
                return "F";
            default:
                return null;
        }
    }

    /** 客观题答案规范化：trim + 大写；多选拆分去重排序后用逗号重拼 */
    public static String normalizeAnswer(String form, String raw) {
        if (raw == null) {
            return null;
        }
        String v = raw.trim().toUpperCase();
        if (v.isEmpty()) {
            return null;
        }
        if (JUDGE.equals(form)) {
            return normalizeJudge(v);
        }
        if (MULTI.equals(form)) {
            String[] parts = v.split("[,，、;；\\s]+");
            java.util.TreeSet<String> set = new java.util.TreeSet<>();
            for (String p : parts) {
                String t = p.trim();
                if (!t.isEmpty()) {
                    set.add(t);
                }
            }
            return String.join(",", set);
        }
        // SINGLE
        return v;
    }
}

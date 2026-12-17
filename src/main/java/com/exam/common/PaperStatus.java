package com.exam.common;

/**
 * 试卷实例状态（docs/04 4.1）与交卷类型。
 */
public final class PaperStatus {

    private PaperStatus() {
    }

    public static final String NOT_STARTED = "NOT_STARTED";
    public static final String IN_PROGRESS = "IN_PROGRESS";
    public static final String SUBMITTED = "SUBMITTED";
    public static final String FORCE_SUBMITTED = "FORCE_SUBMITTED";

    /** 交卷类型 */
    public static final String SUBMIT_MANUAL = "MANUAL";
    public static final String SUBMIT_TIMEOUT = "TIMEOUT";
    public static final String SUBMIT_SWITCH_LIMIT = "SWITCH_LIMIT";
    public static final String SUBMIT_TEACHER_FORCE = "TEACHER_FORCE";

    public static boolean isSubmitted(String status) {
        return SUBMITTED.equals(status) || FORCE_SUBMITTED.equals(status);
    }

    public static String label(String status) {
        if (status == null) {
            return "";
        }
        switch (status) {
            case NOT_STARTED: return "未开始";
            case IN_PROGRESS: return "作答中";
            case SUBMITTED: return "已交卷";
            case FORCE_SUBMITTED: return "强制交卷";
            default: return status;
        }
    }

    public static String submitTypeLabel(String submitType) {
        if (submitType == null) {
            return "";
        }
        switch (submitType) {
            case SUBMIT_MANUAL: return "主动交卷";
            case SUBMIT_TIMEOUT: return "超时强制交卷";
            case SUBMIT_SWITCH_LIMIT: return "切屏超限强制交卷";
            case SUBMIT_TEACHER_FORCE: return "教师强制交卷";
            default: return submitType;
        }
    }
}

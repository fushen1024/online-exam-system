package com.exam.common;

/**
 * 消息类型（docs/02 3.18）。
 */
public final class MsgType {

    private MsgType() {
    }

    public static final String EXAM = "EXAM";
    public static final String GRADE = "GRADE";
    public static final String CLASS = "CLASS";
    public static final String SYSTEM = "SYSTEM";

    public static final String TARGET_CLASS = "CLASS";
    public static final String TARGET_USER = "USER";

    public static String label(String msgType) {
        if (msgType == null) {
            return "";
        }
        switch (msgType) {
            case EXAM: return "考试通知";
            case GRADE: return "成绩通知";
            case CLASS: return "班级通知";
            case SYSTEM: return "系统通知";
            default: return msgType;
        }
    }
}

package com.exam.common;

/**
 * 考试状态机（docs/04 3.1）。
 */
public final class ExamStatus {

    private ExamStatus() {
    }

    public static final String DRAFT = "DRAFT";
    public static final String PUBLISHED = "PUBLISHED";
    public static final String ONGOING = "ONGOING";
    public static final String ENDED = "ENDED";
    public static final String GRADING = "GRADING";
    public static final String GRADED = "GRADED";

    /** 是否允许学生进入作答 */
    public static boolean canEnter(String status) {
        return ONGOING.equals(status);
    }

    /** 是否允许批改 / 复核 */
    public static boolean canGrade(String status) {
        return ENDED.equals(status) || GRADING.equals(status) || GRADED.equals(status);
    }

    public static String label(String status) {
        if (status == null) {
            return "";
        }
        switch (status) {
            case DRAFT: return "草稿";
            case PUBLISHED: return "已发布";
            case ONGOING: return "进行中";
            case ENDED: return "已结束";
            case GRADING: return "批改中";
            case GRADED: return "批改完成";
            default: return status;
        }
    }
}

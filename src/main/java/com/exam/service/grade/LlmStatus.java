package com.exam.service.grade;

/**
 * 成绩表 {@code llm_status} 取值（docs/02 3.14）。
 */
public final class LlmStatus {

    private LlmStatus() {
    }

    /** 无主观题 */
    public static final String NONE = "NONE";
    /** 存在未批改的主观题 */
    public static final String PENDING = "PENDING";
    /** 主观题全部批改完成 */
    public static final String DONE = "DONE";
    /** 批量批改部分失败，待人工批改 */
    public static final String PARTIAL_FAILED = "PARTIAL_FAILED";

    public static String label(String status) {
        if (status == null) {
            return "";
        }
        switch (status) {
            case NONE: return "无主观题";
            case PENDING: return "待批改";
            case DONE: return "已批改";
            case PARTIAL_FAILED: return "待人工批改";
            default: return status;
        }
    }
}

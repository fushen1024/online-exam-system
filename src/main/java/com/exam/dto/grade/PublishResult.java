package com.exam.dto.grade;

import lombok.Data;

/**
 * 发布成绩结果（F-86）。
 */
@Data
public class PublishResult {

    private Long examId;
    private String examTitle;
    /** 班级学生数（通知人数） */
    private Integer notifiedCount;
    /** 已交卷份数 */
    private Integer submittedCount;
    /** 是否为重新发布（此前已发布过） */
    private boolean republished;
    private String message;

    public static PublishResult of(Long examId, String examTitle, int notifiedCount,
                                   int submittedCount, boolean republished) {
        PublishResult r = new PublishResult();
        r.setExamId(examId);
        r.setExamTitle(examTitle);
        r.setNotifiedCount(notifiedCount);
        r.setSubmittedCount(submittedCount);
        r.setRepublished(republished);
        r.setMessage(republished
                ? "成绩已重新发布，已再次通知班级全体学生"
                : "成绩已发布，已通知班级全体学生");
        return r;
    }
}

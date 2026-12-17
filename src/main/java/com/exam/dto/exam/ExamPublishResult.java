package com.exam.dto.exam;

import lombok.Data;

/**
 * 发布考试结果（F-65、B-03）。
 */
@Data
public class ExamPublishResult {

    private Long examId;

    /** 发布后的状态 */
    private String status;

    /** 班级学生数 */
    private int studentCount;

    /** 是否已推送考试通知 */
    private boolean notified;

    /** 面向教师的提示：班级无学生时提示"当前班级暂无学生" */
    private String message;
}

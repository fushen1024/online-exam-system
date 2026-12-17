package com.exam.dto.clazz;

import lombok.Data;

/**
 * 教师向班级全体学生发送通知的请求。
 */
@Data
public class ClassNotifyRequest {

    private Long classId;

    /** 标题，1–150 位 */
    private String title;

    /** 正文，1–1000 位 */
    private String content;
}

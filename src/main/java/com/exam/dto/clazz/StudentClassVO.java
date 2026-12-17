package com.exam.dto.clazz;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学生端「我的班级」列表项。
 */
@Data
public class StudentClassVO {

    private Long id;
    private String name;
    private String classCode;
    private String description;
    private Integer studentCount;
    /** 创建教师姓名 */
    private String teacherName;
    /** 本人加入时间 */
    private LocalDateTime joinedAt;
}

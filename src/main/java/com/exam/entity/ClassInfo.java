package com.exam.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 班级。表 class_info。
 */
@Data
public class ClassInfo {

    private Long id;
    private String name;
    /** 6 位班级码 */
    private String classCode;
    /** 创建教师 */
    private Long teacherId;
    private String description;
    /** 冗余计数 */
    private Integer studentCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

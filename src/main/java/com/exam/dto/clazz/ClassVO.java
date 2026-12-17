package com.exam.dto.clazz;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 教师端班级列表项。
 */
@Data
public class ClassVO {

    private Long id;
    private String name;
    /** 6 位班级码 */
    private String classCode;
    private String description;
    private Integer studentCount;
    private LocalDateTime createdAt;
}

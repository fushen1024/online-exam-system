package com.exam.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 班级成员。表 class_member。
 */
@Data
public class ClassMember {

    private Long id;
    private Long classId;
    private Long studentId;
    private LocalDateTime joinedAt;

    // ---- 关联展示字段（查询时 JOIN 填充，非表字段） ----
    private String studentNo;
    private String realName;
    private String username;
}

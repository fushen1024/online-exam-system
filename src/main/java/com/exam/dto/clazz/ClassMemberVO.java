package com.exam.dto.clazz;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 班级成员列表项（学号、姓名、加入时间）。
 */
@Data
public class ClassMemberVO {

    private Long studentId;
    private String studentNo;
    private String realName;
    private String username;
    private LocalDateTime joinedAt;
}

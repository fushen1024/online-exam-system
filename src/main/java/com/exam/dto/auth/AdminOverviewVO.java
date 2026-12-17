package com.exam.dto.auth;

import lombok.Data;

/**
 * 管理员全局概览统计（docs/01 F-14）。
 */
@Data
public class AdminOverviewVO {

    /** 教师数 */
    private int teacherCount;

    /** 学生数 */
    private int studentCount;

    /** 班级数 */
    private int classCount;

    /** 考试数 */
    private int examCount;

    /** 录屏存储占用（字节），统计未删除分片的 file_size 之和 */
    private long recordStorageBytes;
}

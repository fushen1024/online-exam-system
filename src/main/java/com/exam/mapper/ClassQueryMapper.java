package com.exam.mapper;

import com.exam.entity.ClassInfo;
import com.exam.entity.SysUser;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 班级只读查询（共享核心）。
 * <p>
 * 供考试发布、学生进入考试、成绩发布等跨模块场景使用。
 * 班级 CRUD 由 ClassInfoMapper / ClassMemberMapper 负责，二者互不干扰。
 */
public interface ClassQueryMapper {

    ClassInfo selectById(@Param("id") Long id);

    /** 教师访问必须带 teacherId 条件 */
    ClassInfo selectByIdAndTeacher(@Param("id") Long id, @Param("teacherId") Long teacherId);

    /** 学生已加入的班级 ID 列表 */
    List<Long> selectClassIdsByStudent(@Param("studentId") Long studentId);

    /** 学生是否在该班级中：1 是 / 0 否 */
    int isMember(@Param("classId") Long classId, @Param("studentId") Long studentId);

    /** 班级全部学生 ID */
    List<Long> selectStudentIdsByClass(@Param("classId") Long classId);

    /** 班级全部学生账号（含学号、姓名），供监考看板列出未开考学生 */
    List<SysUser> selectStudentsByClass(@Param("classId") Long classId);

    /** 班级学生数 */
    int countMembers(@Param("classId") Long classId);

    /** 全局班级数（管理员概览） */
    int countAll();
}

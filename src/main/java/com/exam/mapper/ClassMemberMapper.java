package com.exam.mapper;

import com.exam.entity.ClassMember;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 班级成员 Mapper（M1 归属）。
 * <p>
 * 教师端操作一律带 teacher_id 条件（通过 JOIN class_info 校验归属），
 * 学生端操作一律带 student_id 条件。
 */
public interface ClassMemberMapper {

    int insert(ClassMember member);

    /** 教师端成员列表（分页）：JOIN class_info 校验 teacher_id 归属 */
    List<ClassMember> selectMembersPage(@Param("classId") Long classId,
                                        @Param("teacherId") Long teacherId,
                                        @Param("offset") int offset,
                                        @Param("size") int size);

    long countMembersByTeacher(@Param("classId") Long classId,
                               @Param("teacherId") Long teacherId);

    /** 教师移除成员：JOIN class_info 校验 teacher_id 归属 */
    int deleteByClassAndStudent(@Param("classId") Long classId,
                                @Param("studentId") Long studentId,
                                @Param("teacherId") Long teacherId);

    /** 删除班级时级联清空成员（调用前已校验班级归属） */
    int deleteByClassId(@Param("classId") Long classId);

    /** 学生退出班级：必须带 student_id 条件 */
    int deleteByStudent(@Param("classId") Long classId, @Param("studentId") Long studentId);

    /** 学生是否已在班级中：1 是 / 0 否 */
    int countByClassAndStudent(@Param("classId") Long classId, @Param("studentId") Long studentId);

    /** 教师名下所有班级的去重学生数（教师工作台统计） */
    int countDistinctStudentsByTeacher(@Param("teacherId") Long teacherId);
}

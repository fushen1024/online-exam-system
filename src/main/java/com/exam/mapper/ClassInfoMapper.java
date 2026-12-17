package com.exam.mapper;

import com.exam.dto.clazz.StudentClassVO;
import com.exam.entity.ClassInfo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 班级表 Mapper（M1 归属）。
 * <p>
 * 只读查询（按 ID / 按教师 / 成员判断）复用共享的 {@link ClassQueryMapper}，
 * 本 Mapper 负责班级 CRUD、班级码唯一性校验与冗余计数维护。
 */
public interface ClassInfoMapper {

    int insert(ClassInfo classInfo);

    /** 编辑班级：必须带 teacher_id 条件 */
    int update(ClassInfo classInfo);

    /** 删除班级：必须带 teacher_id 条件 */
    int deleteByIdAndTeacher(@Param("id") Long id, @Param("teacherId") Long teacherId);

    /** 教师端班级列表（分页），必须带 teacher_id 条件 */
    List<ClassInfo> selectByTeacherPage(@Param("teacherId") Long teacherId,
                                        @Param("keyword") String keyword,
                                        @Param("offset") int offset,
                                        @Param("size") int size);

    long countByTeacher(@Param("teacherId") Long teacherId, @Param("keyword") String keyword);

    /** 教师端班级下拉（全量），必须带 teacher_id 条件 */
    List<ClassInfo> selectByTeacher(@Param("teacherId") Long teacherId);

    /** 班级码是否已被占用 */
    int countByClassCode(@Param("classCode") String classCode);

    /** 重新生成班级码：必须带 teacher_id 条件 */
    int updateClassCode(@Param("id") Long id,
                        @Param("teacherId") Long teacherId,
                        @Param("classCode") String classCode);

    /** 按冗余计数重算 student_count（以 class_member 实际行数为准） */
    int refreshStudentCount(@Param("id") Long id);

    /** 学生端：按班级码查班级 */
    ClassInfo selectByClassCode(@Param("classCode") String classCode);

    /** 学生端：我的班级列表（带教师姓名与加入时间） */
    List<StudentClassVO> selectByStudent(@Param("studentId") Long studentId);
}

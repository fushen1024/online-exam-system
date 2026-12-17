package com.exam.mapper;

import com.exam.entity.Exam;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 考试表 Mapper（共享核心，修改前请确认影响范围）。
 */
public interface ExamMapper {

    int insert(Exam exam);

    int update(Exam exam);

    int deleteById(@Param("id") Long id);

    Exam selectById(@Param("id") Long id);

    /** 教师访问必须带 teacherId 条件 */
    Exam selectByIdAndTeacher(@Param("id") Long id, @Param("teacherId") Long teacherId);

    List<Exam> selectByTeacher(@Param("teacherId") Long teacherId,
                              @Param("status") String status);

    List<Exam> selectByClassId(@Param("classId") Long classId);

    /** 学生可见的考试（所在班级 + 已发布及之后状态） */
    List<Exam> selectByStudent(@Param("studentId") Long studentId);

    /** 学生端三栏列表用：返回全部已发布考试，由 Service 分栏 */
    List<Exam> selectByStudentWithClass(@Param("studentId") Long studentId);

    int countByRuleId(@Param("ruleId") Long ruleId);

    int countByClassId(@Param("classId") Long classId);

    /** 发布：DRAFT → PUBLISHED */
    int updateStatusConditional(@Param("id") Long id,
                                @Param("fromStatus") String fromStatus,
                                @Param("toStatus") String toStatus);

    /** 撤回：PUBLISHED → DRAFT（仅未开始） */
    int withdraw(@Param("id") Long id, @Param("now") LocalDateTime now);

    /** 提前结束：ONGOING → ENDED */
    int endEarly(@Param("id") Long id);

    int updateGradePublished(@Param("id") Long id);

    // ================= 定时任务（幂等批量更新） =================

    /** PUBLISHED → ONGOING */
    int updatePublishedToOngoing(@Param("now") LocalDateTime now);

    /** ONGOING → ENDED */
    int updateOngoingToEnded(@Param("now") LocalDateTime now);

    /** ENDED → GRADING */
    int updateEndedToGrading();

    // ================= 统计 =================

    int countAll();

    int countByStatus(@Param("status") String status);
}

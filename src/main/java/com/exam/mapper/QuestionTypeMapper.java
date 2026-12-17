package com.exam.mapper;

import com.exam.entity.QuestionType;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 题型字典 Mapper（M2 归属）。
 * <p>
 * 内置题型 {@code teacher_id IS NULL}，自定义题型归属具体教师。
 * 所有查询均带 {@code teacher_id} 条件（内置题型以 {@code teacher_id IS NULL} 表达）。
 */
public interface QuestionTypeMapper {

    /**
     * 教师可见的全部题型（内置 + 本人自定义，含已停用），带该题型下的可用题目数量。
     */
    List<QuestionType> selectWithCount(@Param("teacherId") Long teacherId);

    /** 教师可见的启用题型（内置 + 本人自定义） */
    List<QuestionType> selectEnabled(@Param("teacherId") Long teacherId);

    /** 教师可见的全部题型（内置 + 本人自定义，含已停用），不带题目数 */
    List<QuestionType> selectAllVisible(@Param("teacherId") Long teacherId);

    /** 按 ID 取题型（仅限内置或本人自定义） */
    QuestionType selectByIdAndTeacher(@Param("id") Long id, @Param("teacherId") Long teacherId);

    /** 按名称取题型（仅限内置或本人自定义，含已停用） */
    QuestionType selectByNameAndTeacher(@Param("name") String name, @Param("teacherId") Long teacherId);

    /** 同名题型数量（内置 + 本人自定义），用于重名校验 */
    int countByNameAndTeacher(@Param("name") String name, @Param("teacherId") Long teacherId);

    /** 新增自定义题型 */
    int insert(QuestionType questionType);

    /**
     * 编辑自定义题型：可改 name / sort_order，**不可改 answer_form**。
     * 必须带 {@code teacher_id} 条件。
     */
    int updateCustom(@Param("id") Long id,
                     @Param("teacherId") Long teacherId,
                     @Param("name") String name,
                     @Param("sortOrder") Integer sortOrder);

    /** 内置题型仅可改排序（teacher_id IS NULL） */
    int updateBuiltinSortOrder(@Param("id") Long id, @Param("sortOrder") Integer sortOrder);

    /** 启用 / 停用自定义题型，必须带 {@code teacher_id} 条件 */
    int updateEnabled(@Param("id") Long id,
                      @Param("teacherId") Long teacherId,
                      @Param("enabled") Integer enabled);

    /** 统计某题型下该教师的可用题目数 */
    int countQuestions(@Param("typeId") Long typeId, @Param("teacherId") Long teacherId);
}

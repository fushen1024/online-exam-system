package com.exam.mapper;

import com.exam.entity.Question;
import com.exam.entity.QuestionOption;
import com.exam.entity.QuestionType;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 题目只读查询（共享核心）。
 * <p>
 * 供组卷规则校验、随机抽题、快照写入使用。
 * 题库 CRUD 由 QuestionMapper 负责，二者互不干扰。
 */
public interface QuestionQueryMapper {

    /**
     * 按明细条件精确统计可用题量（组卷边界校验的核心口径）。
     *
     * @param knowledgeList 知识点过滤，可为 null 或空（表示不过滤）
     */
    int countAvailable(@Param("teacherId") Long teacherId,
                       @Param("typeId") Long typeId,
                       @Param("difficultyMin") Integer difficultyMin,
                       @Param("difficultyMax") Integer difficultyMax,
                       @Param("knowledgeList") List<String> knowledgeList);

    /** 抽取候选题目 ID（仅查 id，覆盖索引），按 id 升序 */
    List<Long> selectIdsByFilter(@Param("teacherId") Long teacherId,
                                 @Param("typeId") Long typeId,
                                 @Param("difficultyMin") Integer difficultyMin,
                                 @Param("difficultyMax") Integer difficultyMax,
                                 @Param("knowledgeList") List<String> knowledgeList);

    /** 按主键批量取题目详情（含题型名与答案形态） */
    List<Question> selectByIds(@Param("ids") List<Long> ids);

    /** 按题目批量取选项（按 sort_order 升序） */
    List<QuestionOption> selectOptionsByQuestionIds(@Param("questionIds") List<Long> questionIds);

    /** 教师可见题型：内置（teacher_id IS NULL）+ 本人自定义 */
    List<QuestionType> selectTypesForTeacher(@Param("teacherId") Long teacherId);

    QuestionType selectTypeById(@Param("id") Long id);

    /** 各题型可用题量统计（组卷界面实时显示） */
    List<QuestionType> selectTypeStats(@Param("teacherId") Long teacherId);

    /** 教师题库总题量（启用状态） */
    int countByTeacher(@Param("teacherId") Long teacherId);
}

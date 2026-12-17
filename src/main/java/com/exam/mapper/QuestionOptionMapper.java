package com.exam.mapper;

import com.exam.entity.QuestionOption;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 题目选项 Mapper（M2 归属）。
 * <p>
 * 选项本身无 teacher_id，归属通过 question_id 关联的题目保证；
 * 调用方必须先校验题目归属（{@code QuestionMapper.selectByIdAndTeacher}）。
 */
public interface QuestionOptionMapper {

    /** 按题目取选项（按 sort_order 升序） */
    List<QuestionOption> selectByQuestionId(@Param("questionId") Long questionId);

    /** 批量新增选项 */
    int batchInsert(@Param("list") List<QuestionOption> list);

    /** 删除某题目的全部选项（编辑时重建） */
    int deleteByQuestionId(@Param("questionId") Long questionId);
}

package com.exam.service.question;

import com.exam.common.PageResult;
import com.exam.dto.question.QuestionSaveRequest;
import com.exam.dto.question.QuestionStatVO;
import com.exam.dto.question.QuestionVO;
import com.exam.entity.Question;

import java.util.List;

/**
 * 题库服务（F-30 ~ F-37、F-40）。
 */
public interface QuestionService {

    /** 分页查询（必须带 teacher_id 条件、只查 enabled=1） */
    PageResult<QuestionVO> pageQuestions(Long teacherId, Long typeId, Integer difficultyMin,
                                         Integer difficultyMax, String knowledge, String keyword,
                                         Integer page, Integer size);

    /** 题目详情（含选项） */
    QuestionVO getDetail(Long teacherId, Long questionId);

    /** 新增题目（含答案形态校验与题干查重） */
    QuestionVO createQuestion(Long teacherId, QuestionSaveRequest request);

    /** 编辑题目 */
    QuestionVO updateQuestion(Long teacherId, QuestionSaveRequest request);

    /** 批量软删除（enabled=0） */
    int deleteQuestions(Long teacherId, List<Long> ids);

    /** 各题型可用题量统计（组卷界面实时显示） */
    QuestionStatVO stat(Long teacherId);

    /** 内部：取本人题目，不存在抛业务异常 */
    Question requireOwnedQuestion(Long teacherId, Long questionId);
}

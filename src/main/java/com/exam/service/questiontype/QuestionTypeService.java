package com.exam.service.questiontype;

import com.exam.dto.question.QuestionTypeSaveRequest;
import com.exam.dto.question.QuestionTypeVO;
import com.exam.entity.QuestionType;

import java.util.List;

/**
 * 题型管理服务（F-38、F-39）。
 */
public interface QuestionTypeService {

    /** 教师可见的全部题型（含已停用），带该题型下的可用题目数量 */
    List<QuestionTypeVO> listTypes(Long teacherId);

    /** 教师可见的启用题型（下拉用） */
    List<QuestionTypeVO> listEnabledTypes(Long teacherId);

    /** 新增自定义题型：answerForm 必填且创建后不可修改；不得与内置题型或本人已有题型重名 */
    QuestionTypeVO createType(Long teacherId, QuestionTypeSaveRequest request);

    /** 编辑题型：内置题型仅可改 sortOrder；自定义题型可改 name / sortOrder */
    QuestionTypeVO updateType(Long teacherId, QuestionTypeSaveRequest request);

    /** 启用 / 停用自定义题型（内置题型不可停用） */
    QuestionTypeVO toggleType(Long teacherId, Long typeId, boolean enabled);

    /** 取教师可用的题型（内置或本人自定义且启用），不存在则抛业务异常 */
    QuestionType requireUsableType(Long teacherId, Long typeId);

    /** 内部：按名称取可见题型（含已停用），不存在返回 null */
    QuestionType findByName(Long teacherId, String name);

    /** 内部：教师可见的全部题型实体（含已停用），导出用 */
    List<QuestionType> listVisibleTypes(Long teacherId);

    /** 内部：新增自定义题型并返回实体 */
    QuestionType createInternal(Long teacherId, String name, String answerForm, Integer sortOrder);
}

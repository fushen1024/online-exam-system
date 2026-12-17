package com.exam.service.questiontype.impl;

import com.exam.common.AnswerForm;
import com.exam.common.BizException;
import com.exam.dto.question.QuestionTypeSaveRequest;
import com.exam.dto.question.QuestionTypeVO;
import com.exam.entity.QuestionType;
import com.exam.mapper.QuestionTypeMapper;
import com.exam.service.questiontype.QuestionTypeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 题型管理服务实现。
 */
@Service
public class QuestionTypeServiceImpl implements QuestionTypeService {

    private static final Logger log = LoggerFactory.getLogger(QuestionTypeServiceImpl.class);

    /** 题型名长度下限 */
    private static final int NAME_MIN = 2;
    /** 题型名长度上限 */
    private static final int NAME_MAX = 50;

    private final QuestionTypeMapper questionTypeMapper;

    @Autowired
    public QuestionTypeServiceImpl(QuestionTypeMapper questionTypeMapper) {
        this.questionTypeMapper = questionTypeMapper;
    }

    @Override
    public List<QuestionTypeVO> listTypes(Long teacherId) {
        return toVOList(questionTypeMapper.selectWithCount(teacherId));
    }

    @Override
    public List<QuestionTypeVO> listEnabledTypes(Long teacherId) {
        return toVOList(questionTypeMapper.selectEnabled(teacherId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuestionTypeVO createType(Long teacherId, QuestionTypeSaveRequest request) {
        if (request == null) {
            throw BizException.badRequest("请填写题型信息");
        }
        String name = requireName(request.getName());
        String answerForm = request.getAnswerForm() == null ? null : request.getAnswerForm().trim().toUpperCase();
        if (answerForm == null || answerForm.isEmpty()) {
            throw BizException.badRequest("必须选择答案形态");
        }
        if (!AnswerForm.isValid(answerForm)) {
            throw BizException.badRequest("答案形态必须为 SINGLE / MULTI / JUDGE / TEXT 之一");
        }
        if (questionTypeMapper.countByNameAndTeacher(name, teacherId) > 0) {
            throw BizException.conflict("题型「" + name + "」已存在，请勿重复创建");
        }

        QuestionType created = createInternal(teacherId, name, answerForm, normalizeSortOrder(request.getSortOrder()));
        log.info("教师新增题型 typeId={} teacherId={} name={} answerForm={}",
                created.getId(), teacherId, name, answerForm);
        return toVO(created, 0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuestionTypeVO updateType(Long teacherId, QuestionTypeSaveRequest request) {
        if (request == null || request.getId() == null) {
            throw BizException.badRequest("题型 ID 不能为空");
        }
        QuestionType exists = requireVisibleType(teacherId, request.getId());
        Integer sortOrder = normalizeSortOrder(request.getSortOrder());

        if (exists.isBuiltin()) {
            // 内置题型仅可改排序，name 与 answer_form 均不可修改
            if (request.getName() != null && !request.getName().isBlank()
                    && !exists.getName().equals(request.getName().trim())) {
                throw BizException.forbidden("内置题型不可修改名称");
            }
            if (request.getAnswerForm() != null && !request.getAnswerForm().isBlank()
                    && !exists.getAnswerForm().equalsIgnoreCase(request.getAnswerForm().trim())) {
                throw BizException.forbidden("内置题型不可修改答案形态");
            }
            int rows = questionTypeMapper.updateBuiltinSortOrder(exists.getId(), sortOrder);
            if (rows == 0) {
                throw BizException.notFound("题型不存在或无权操作");
            }
            exists.setSortOrder(sortOrder);
            log.info("教师调整内置题型排序 typeId={} teacherId={} sortOrder={}", exists.getId(), teacherId, sortOrder);
            return toVO(exists, safeCount(teacherId, exists.getId()));
        }

        if (request.getAnswerForm() != null && !request.getAnswerForm().isBlank()
                && !exists.getAnswerForm().equalsIgnoreCase(request.getAnswerForm().trim())) {
            throw BizException.forbidden("答案形态创建后不可修改");
        }

        String name = exists.getName();
        if (request.getName() != null && !request.getName().isBlank()) {
            name = requireName(request.getName());
            if (!name.equals(exists.getName())
                    && questionTypeMapper.countByNameAndTeacher(name, teacherId) > 0) {
                throw BizException.conflict("题型「" + name + "」已存在，请勿重复创建");
            }
        }

        int rows = questionTypeMapper.updateCustom(exists.getId(), teacherId, name, sortOrder);
        if (rows == 0) {
            throw BizException.notFound("题型不存在或无权操作");
        }
        exists.setName(name);
        exists.setSortOrder(sortOrder);
        log.info("教师编辑题型 typeId={} teacherId={} name={} sortOrder={}", exists.getId(), teacherId, name, sortOrder);
        return toVO(exists, safeCount(teacherId, exists.getId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuestionTypeVO toggleType(Long teacherId, Long typeId, boolean enabled) {
        if (typeId == null) {
            throw BizException.badRequest("题型 ID 不能为空");
        }
        QuestionType exists = requireVisibleType(teacherId, typeId);
        if (exists.isBuiltin()) {
            throw BizException.forbidden("内置题型不可停用");
        }
        int rows = questionTypeMapper.updateEnabled(exists.getId(), teacherId, enabled ? 1 : 0);
        if (rows == 0) {
            throw BizException.notFound("题型不存在或无权操作");
        }
        exists.setEnabled(enabled ? 1 : 0);
        log.info("教师{}题型 typeId={} teacherId={}", enabled ? "启用" : "停用", exists.getId(), teacherId);
        return toVO(exists, safeCount(teacherId, exists.getId()));
    }

    @Override
    public QuestionType requireUsableType(Long teacherId, Long typeId) {
        if (typeId == null) {
            throw BizException.badRequest("请选择题型");
        }
        QuestionType type = requireVisibleType(teacherId, typeId);
        if (!type.isActive()) {
            throw BizException.badRequest("题型「" + type.getName() + "」已停用，无法使用");
        }
        return type;
    }

    @Override
    public QuestionType findByName(Long teacherId, String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        return questionTypeMapper.selectByNameAndTeacher(name.trim(), teacherId);
    }

    @Override
    public List<QuestionType> listVisibleTypes(Long teacherId) {
        return questionTypeMapper.selectAllVisible(teacherId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuestionType createInternal(Long teacherId, String name, String answerForm, Integer sortOrder) {
        QuestionType type = new QuestionType();
        type.setName(name);
        type.setAnswerForm(answerForm);
        type.setTeacherId(teacherId);
        type.setSortOrder(normalizeSortOrder(sortOrder));
        type.setEnabled(1);
        questionTypeMapper.insert(type);
        return type;
    }

    // ================= 内部方法 =================

    private QuestionType requireVisibleType(Long teacherId, Long typeId) {
        QuestionType type = questionTypeMapper.selectByIdAndTeacher(typeId, teacherId);
        if (type == null) {
            throw BizException.notFound("题型不存在或无权访问");
        }
        return type;
    }

    private String requireName(String name) {
        String v = name == null ? null : name.trim();
        if (v == null || v.isEmpty()) {
            throw BizException.badRequest("题型名称不能为空");
        }
        if (v.length() < NAME_MIN || v.length() > NAME_MAX) {
            throw BizException.badRequest("题型名称必须为 " + NAME_MIN + "–" + NAME_MAX + " 位");
        }
        return v;
    }

    private Integer normalizeSortOrder(Integer sortOrder) {
        return sortOrder == null ? 0 : sortOrder;
    }

    private int safeCount(Long teacherId, Long typeId) {
        return questionTypeMapper.countQuestions(typeId, teacherId);
    }

    private List<QuestionTypeVO> toVOList(List<QuestionType> list) {
        List<QuestionTypeVO> vos = new ArrayList<>(list == null ? 0 : list.size());
        if (list == null) {
            return vos;
        }
        for (QuestionType type : list) {
            vos.add(toVO(type, type.getQuestionCount() == null ? 0 : type.getQuestionCount()));
        }
        return vos;
    }

    private QuestionTypeVO toVO(QuestionType type, int questionCount) {
        QuestionTypeVO vo = new QuestionTypeVO();
        vo.setId(type.getId());
        vo.setName(type.getName());
        vo.setAnswerForm(type.getAnswerForm());
        vo.setAutoGradable(AnswerForm.autoGradable(type.getAnswerForm()));
        vo.setBuiltin(type.isBuiltin());
        vo.setTeacherId(type.getTeacherId());
        vo.setSortOrder(type.getSortOrder());
        vo.setEnabled(type.getEnabled());
        vo.setQuestionCount(questionCount);
        vo.setCreatedAt(type.getCreatedAt());
        return vo;
    }
}

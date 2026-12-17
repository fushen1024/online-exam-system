package com.exam.mapper;

import com.exam.entity.PaperRule;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 组卷规则主表 Mapper（M3 模块自有）。
 * <p>
 * 教师端所有查询与变更必须带 {@code teacherId} 条件。
 */
public interface PaperRuleMapper {

    /** 新增规则，返回影响行数；主键回填到 {@code rule.id} */
    int insert(PaperRule rule);

    /** 编辑规则（必须带 teacherId 条件） */
    int update(PaperRule rule);

    /** 删除规则（必须带 teacherId 条件） */
    int deleteByIdAndTeacher(@Param("id") Long id, @Param("teacherId") Long teacherId);

    /** 教师访问必须带 teacherId 条件 */
    PaperRule selectByIdAndTeacher(@Param("id") Long id, @Param("teacherId") Long teacherId);

    /** 教师规则列表（含引用该规则的考试数量 examCount） */
    List<PaperRule> selectByTeacher(@Param("teacherId") Long teacherId);

    /** 教师名下规则数 */
    int countByTeacher(@Param("teacherId") Long teacherId);
}

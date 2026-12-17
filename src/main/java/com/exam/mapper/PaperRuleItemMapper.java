package com.exam.mapper;

import com.exam.entity.PaperRuleItem;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 组卷规则明细表 Mapper（M3 模块自有）。
 */
public interface PaperRuleItemMapper {

    /** 批量插入明细 */
    int insertBatch(@Param("list") List<PaperRuleItem> list);

    /** 按规则删除全部明细 */
    int deleteByRuleId(@Param("ruleId") Long ruleId);

    /** 按规则查明细，按 sort_order 升序（含题型名与答案形态） */
    List<PaperRuleItem> selectByRuleId(@Param("ruleId") Long ruleId);

    /** 批量按规则查明细（列表页填充用），按 rule_id、sort_order 升序 */
    List<PaperRuleItem> selectByRuleIds(@Param("ruleIds") List<Long> ruleIds);
}

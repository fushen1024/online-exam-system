package com.exam.dto.rule;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 新增 / 编辑组卷规则请求（F-50 ~ F-53）。
 * <p>
 * 校验顺序见 docs/04 1.3，任一失败整体拒绝并返回全部问题项。
 */
@Data
public class RuleSaveRequest {

    /** 编辑时必填 */
    private Long id;

    /** 规则名，1–100 位 */
    private String name;

    /** 总分 */
    private BigDecimal totalScore;

    /** 建议时长（分钟） */
    private Integer suggestDuration;

    /** 描述，≤255 位 */
    private String description;

    /** 明细，至少 1 条 */
    private List<RuleItemRequest> items = new ArrayList<>();
}

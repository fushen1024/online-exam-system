package com.exam.dto.rule;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 组卷规则响应（F-50 ~ F-54）。
 */
@Data
public class RuleVO {

    private Long id;
    private String name;
    private BigDecimal totalScore;
    private Integer suggestDuration;
    private String description;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 引用该规则的考试数量（> 0 时不可删除） */
    private Integer examCount;

    /** 明细（按 sortOrder 升序） */
    private List<RuleItemVO> items = new ArrayList<>();
}

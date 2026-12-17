package com.exam.dto.rule;

import lombok.Data;

/**
 * 组卷题量问题项（B-01 / F-53）。
 * <p>
 * 序列化为 {@code {"typeId":1,"typeName":"单选题","required":20,"available":12}}。
 */
@Data
public class RuleProblem {

    /** 题型 ID */
    private Long typeId;

    /** 题型名称 */
    private String typeName;

    /** 规则要求数量 */
    private Integer required;

    /** 题库当前可用数量（按难度区间 + 知识点精确统计） */
    private Integer available;

    public RuleProblem() {
    }

    public RuleProblem(Long typeId, String typeName, Integer required, Integer available) {
        this.typeId = typeId;
        this.typeName = typeName;
        this.required = required;
        this.available = available;
    }
}

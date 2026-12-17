package com.exam.dto.rule;

import lombok.Data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 规则校验结果（docs/04 1.3）。
 * <p>
 * 校验失败时返回全部问题项，不只第一个。
 * 保存接口失败时以 {@code code=409} 返回，{@code data} 结构为
 * {@code {"problems":[...], "messages":[...]}}。
 */
@Data
public class RuleValidateResult {

    /** 是否通过全部校验 */
    private boolean valid;

    /** 全部问题项（题量边界） */
    private List<RuleProblem> problems = new ArrayList<>();

    /** 全部失败提示文本（按校验顺序） */
    private List<String> messages = new ArrayList<>();

    /** 各明细当前可用题量：key 为明细下标，value 为可用题量 */
    private Map<Integer, Integer> availableByIndex = new LinkedHashMap<>();

    /** 转为 {@code ApiResponse} 的 data 结构 */
    public Map<String, Object> toData() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("problems", problems);
        data.put("messages", messages);
        return data;
    }

    /** 汇总提示文本，用 "；" 连接 */
    public String summaryMessage() {
        if (messages.isEmpty()) {
            return "规则校验未通过";
        }
        return String.join("；", messages);
    }
}

package com.exam.dto.question;

import lombok.Data;

/**
 * 题目选项请求 / 响应项。
 */
@Data
public class OptionItem {

    /** 选项标签：A/B/C… */
    private String label;

    /** 选项内容 */
    private String content;

    /** 是否正确答案（仅响应时由服务端回填，请求侧忽略） */
    private Integer isCorrect;
}

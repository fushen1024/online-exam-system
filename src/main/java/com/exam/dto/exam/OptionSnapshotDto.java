package com.exam.dto.exam;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Data;

/**
 * 试卷选项快照（docs/04 2.4）。
 * <p>
 * 序列化为 {@code [{"label":"A","content":"..."}]}，<b>不含 isCorrect</b>，
 * 正确答案统一由 {@code answerSnapshot} 表达，避免通过选项泄露答案。
 */
@Data
@JsonPropertyOrder({"label", "content"})
public class OptionSnapshotDto {

    /** 选项标签：A/B/C/D… */
    private String label;

    /** 选项内容 */
    private String content;

    public OptionSnapshotDto() {
    }

    public OptionSnapshotDto(String label, String content) {
        this.label = label;
        this.content = content;
    }
}

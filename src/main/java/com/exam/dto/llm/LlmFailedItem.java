package com.exam.dto.llm;

import lombok.Data;

/**
 * 批量批改失败清单条目。
 */
@Data
public class LlmFailedItem {

    private Long paperQuestionId;
    private String studentNo;
    private String reason;

    public static LlmFailedItem of(Long paperQuestionId, String studentNo, String reason) {
        LlmFailedItem item = new LlmFailedItem();
        item.setPaperQuestionId(paperQuestionId);
        item.setStudentNo(studentNo);
        item.setReason(reason);
        return item;
    }
}

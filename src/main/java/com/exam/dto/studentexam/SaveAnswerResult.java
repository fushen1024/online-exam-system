package com.exam.dto.studentexam;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 保存答案结果（docs/03 5.4）。
 * <pre>
 * {"savedAt":"2026-12-14 19:12:33","answeredCount":12}
 * </pre>
 */
@Data
public class SaveAnswerResult {

    private LocalDateTime savedAt;
    /** 已作答题数 */
    private Integer answeredCount;
}

package com.exam.dto.studentexam;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 开始考试结果（docs/03 5.2）。
 * <pre>
 * {"paperId","paperNo","deadlineAt","serverNow","resumed","needRecord","needCamera",
 *  "maxSwitchCount","questionCount"}
 * </pre>
 */
@Data
public class ExamStartResult {

    private Long paperId;
    private String paperNo;
    /** 个人截止时间（服务端计时唯一依据） */
    private LocalDateTime deadlineAt;
    /** 服务端当前时间，前端据此校正本地时钟偏移 */
    private LocalDateTime serverNow;
    /** true 表示断点续答（不重新抽题） */
    private boolean resumed;
    private boolean needRecord;
    private boolean needCamera;
    private Integer maxSwitchCount;
    private Integer questionCount;
    /** 试卷状态：IN_PROGRESS / SUBMITTED / FORCE_SUBMITTED */
    private String status;
    /** 是否应直接跳转结果页（已交卷或已超时被强制交卷） */
    private boolean finished;
}

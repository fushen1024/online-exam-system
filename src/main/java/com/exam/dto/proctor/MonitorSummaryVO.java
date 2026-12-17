package com.exam.dto.proctor;

import lombok.Data;

/**
 * 监考看板汇总（docs/03 4.6）。
 */
@Data
public class MonitorSummaryVO {

    /** 班级学生总数 */
    private int total;
    /** 未进入（未生成试卷或未开始） */
    private int notStarted;
    /** 作答中 */
    private int inProgress;
    /** 已主动交卷 */
    private int submitted;
    /** 被强制交卷 */
    private int forceSubmitted;
}

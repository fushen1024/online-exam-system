package com.exam.dto.proctor;

import lombok.Data;

/**
 * 监考事件上报结果（docs/03 5.6）。
 * <pre>
 * {"switchCount":2,"switchLimit":3,"forceSubmitted":false}
 * </pre>
 */
@Data
public class ProctorEventResult {

    /** 服务端累加后的切屏总次数 */
    private Integer switchCount;
    /** 考试设定的切屏上限 */
    private Integer switchLimit;
    /** 是否已因切屏超限被强制交卷 */
    private boolean forceSubmitted;
    /** 强制交卷类型（未强制交卷时为 null） */
    private String submitType;
    /** 试卷当前状态 */
    private String status;
}

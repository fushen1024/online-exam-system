package com.exam.dto.proctor;

import lombok.Data;

/**
 * 轮询服务端状态结果（docs/03 5.9）。
 * <pre>
 * {"status":"IN_PROGRESS","switchCount":2,"remainingSeconds":1800,
 *  "forceSubmitted":false,"submitType":null}
 * </pre>
 */
@Data
public class ProctorStatusVO {

    private String status;
    private Integer switchCount;
    private Integer switchLimit;
    /** 服务端计算的剩余秒数（已截止为 0） */
    private Long remainingSeconds;
    private boolean forceSubmitted;
    private String submitType;
    /** 教师是否手动强制交卷（前端提示用） */
    private boolean teacherForced;
}

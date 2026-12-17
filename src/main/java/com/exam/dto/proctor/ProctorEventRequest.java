package com.exam.dto.proctor;

import lombok.Data;

/**
 * 监考事件上报请求（docs/03 5.6）。
 * <p>
 * 前端<b>只上报单次事件，绝不上传累计次数</b>，计数由服务端累加。
 */
@Data
public class ProctorEventRequest {

    private Long paperId;
    /** 见 com.exam.common.ProctorEvent */
    private String eventType;
    /** 附加信息 JSON 字符串（最多 500 字符，超长截断） */
    private String detail;
    /** 前端时间戳（毫秒） */
    private Long clientTime;
}

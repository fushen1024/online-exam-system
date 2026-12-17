package com.exam.dto.studentexam;

import lombok.Data;

import java.io.Serializable;

/**
 * 定位校验结果（docs/03 5.1）。
 * <pre>
 * {"passed":false,"distance":86.3,"radius":30,"accuracy":22.1,"reason":"OUT_OF_RANGE"}
 * </pre>
 * <p>
 * 试卷实例尚未生成时，本对象暂存于 Session（服务端，客户端不可篡改），
 * 待 {@code /student/exam/start} 生成实例后再写入 {@code exam_paper} 与 {@code proctor_log}。
 */
@Data
public class LocationCheckResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 是否通过 */
    private boolean passed;
    /** 与考试地点圆心的距离（米） */
    private Double distance;
    /** 允许半径（米） */
    private Integer radius;
    /** 前端上报的定位精度（米） */
    private Double accuracy;
    /** OK / OUT_OF_RANGE / LOW_ACCURACY / EXAM_NOT_OPEN / BYPASSED */
    private String reason;
    /** 面向学生的中文提示 */
    private String message;
}

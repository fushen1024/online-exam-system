package com.exam.dto.clazz;

import lombok.Data;

/**
 * 学生加入班级结果。
 */
@Data
public class JoinClassResult {

    private Long classId;
    private String className;

    /** 本次是否新加入；false 表示已在班级中（提示，不算失败） */
    private boolean joined;

    public static JoinClassResult of(Long classId, String className, boolean joined) {
        JoinClassResult r = new JoinClassResult();
        r.setClassId(classId);
        r.setClassName(className);
        r.setJoined(joined);
        return r;
    }
}

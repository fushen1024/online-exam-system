package com.exam.dto.clazz;

import lombok.Data;

/**
 * 班级新增 / 编辑请求。
 */
@Data
public class ClassSaveRequest {

    /** 编辑时必填 */
    private Long id;

    /** 班级名称，1–100 位 */
    private String name;

    /** 班级描述，≤ 255 位 */
    private String description;
}

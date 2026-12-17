package com.exam.dto.grade;

import lombok.Data;

/**
 * 错题榜条目。
 */
@Data
public class WrongRankVO {

    private Long questionId;
    private Integer sortOrder;
    private String typeName;
    private String stem;
    private Integer wrongCount;
}

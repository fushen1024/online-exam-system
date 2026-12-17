package com.exam.dto.question;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 导入确认入库结果（docs/06 7.2）。
 */
@Data
public class ImportResultVO {

    /** 成功入库题目数 */
    private int inserted;

    /** 因重复被跳过的题目数 */
    private int skippedDuplicate;

    /** 本次自动创建的题型名 */
    private List<String> createdTypes = new ArrayList<>();
}

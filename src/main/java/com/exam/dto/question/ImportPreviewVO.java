package com.exam.dto.question;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 导入预览报告（docs/06 7.1），不入库。
 */
@Data
public class ImportPreviewVO {

    /** 预览缓存标识，服务端缓存 30 分钟 */
    private String importId;

    /** 缓存过期时间（ISO 8601） */
    private String expireAt;

    /** 题目总数 */
    private int total;

    /** 可导入（校验通过且不重复）数量 */
    private int valid;

    /** 与已有题目重复、将被跳过的数量 */
    private int duplicate;

    /** 校验失败数量 */
    private int invalid;

    /** 涉及的题型及是否需要新建 */
    private List<ImportTypeItem> types = new ArrayList<>();

    /** 校验失败的题目，最多前 200 条 */
    private List<ImportErrorRow> errors = new ArrayList<>();

    /** 与已有题目重复，最多前 200 条 */
    private List<ImportDuplicateRow> duplicates = new ArrayList<>();

    /** 有效题目预览，最多前 20 条 */
    private List<ImportPreviewRow> preview = new ArrayList<>();

    /** 错误是否被截断（仅显示前 200 条） */
    private boolean errorsTruncated;

    /** 重复项是否被截断 */
    private boolean duplicatesTruncated;

    /** 汇总提示文案 */
    private String summary;
}

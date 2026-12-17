package com.exam.service.questionimport;

import com.exam.dto.question.ImportPreviewVO;
import com.exam.dto.question.ImportResultVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * 题库 JSON 导入服务（F-34，docs/06 第 7、8 章）。
 */
public interface QuestionImportService {

    /**
     * 阶段一：解析 + 逐题校验 + 查重 + 生成预览（不入库）。
     *
     * @return 预览报告；整体错误（非法 JSON / 版本不匹配等）以 {@code BizException} 抛出
     */
    ImportPreviewVO preview(Long teacherId, MultipartFile file);

    /**
     * 阶段二：确认入库。单事务批量入库，任一失败整体回滚；成功后立即移除缓存。
     */
    ImportResultVO confirm(Long teacherId, String importId);

    /** 清理过期预览缓存，返回清理条数 */
    int cleanExpiredCache();
}

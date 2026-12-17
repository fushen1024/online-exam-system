package com.exam.task;

import com.exam.service.questionimport.QuestionImportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 导入预览缓存清理任务：每 10 分钟清理一次过期缓存（docs/06 11.3）。
 */
@Component
public class ImportCacheCleanJob {

    private static final Logger log = LoggerFactory.getLogger(ImportCacheCleanJob.class);

    private final QuestionImportService questionImportService;

    @Autowired
    public ImportCacheCleanJob(QuestionImportService questionImportService) {
        this.questionImportService = questionImportService;
    }

    /** 每 10 分钟执行一次 */
    @Scheduled(fixedDelay = 10 * 60 * 1000L, initialDelay = 10 * 60 * 1000L)
    public void clean() {
        try {
            int removed = questionImportService.cleanExpiredCache();
            if (removed > 0) {
                log.info("导入预览缓存清理完成，移除 {} 条过期条目", removed);
            }
        } catch (Exception e) {
            // 清理失败不应影响其他定时任务
            log.error("清理导入预览缓存失败", e);
        }
    }
}

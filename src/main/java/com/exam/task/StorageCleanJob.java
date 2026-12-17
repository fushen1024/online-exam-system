package com.exam.task;

import com.exam.dto.proctor.StorageCleanResult;
import com.exam.service.storage.MediaStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 过期录屏与抓拍清理任务（docs/05 13.3、docs/01 F-77、docs/03 第 8 章）。
 * <p>
 * 每日 02:00 执行：
 * <ol>
 *   <li>查 {@code deleted=0 AND expire_at < NOW()} 的录屏与抓拍</li>
 *   <li>逐条删除物理文件（{@code StorageUtil.deleteQuietly}，文件不存在视为已删除）</li>
 *   <li>置 {@code deleted=1, deleted_at=NOW()}</li>
 * </ol>
 * <b>删文件不删数据库行</b>，保留审计记录（"某场考试曾有录屏但已按期清除"）。
 * <p>
 * 任务异常必须捕获并记日志，不能让调度线程池因异常中断。
 */
@Component
public class StorageCleanJob {

    private static final Logger log = LoggerFactory.getLogger(StorageCleanJob.class);

    private final MediaStorageService mediaStorageService;

    @Autowired
    public StorageCleanJob(MediaStorageService mediaStorageService) {
        this.mediaStorageService = mediaStorageService;
    }

    /**
     * 每日 02:00 清理过期录屏分片与抓拍图片。
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void run() {
        try {
            StorageCleanResult result = mediaStorageService.cleanExpired();
            if (result.getRecordScanned() > 0 || result.getSnapshotScanned() > 0) {
                log.info("过期媒体清理完成：录屏分片 扫描 {} / 清理 {}，抓拍 扫描 {} / 清理 {}，"
                                + "释放 {} 字节，失败 {} 条",
                        result.getRecordScanned(), result.getRecordCleaned(),
                        result.getSnapshotScanned(), result.getSnapshotCleaned(),
                        result.getReleasedBytes(), result.getFailed());
            }
        } catch (Exception e) {
            // 捕获全部异常，避免调度线程池中断
            log.error("过期媒体清理任务执行失败", e);
        }
    }
}

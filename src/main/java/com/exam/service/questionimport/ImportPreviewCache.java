package com.exam.service.questionimport;

import com.exam.common.Constants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 导入预览缓存：服务端内存 {@link ConcurrentHashMap} + 30 分钟过期（docs/06 11.3）。
 * <p>
 * 由 {@code com.exam.task.ImportCacheCleanJob} 每 10 分钟清理一次过期条目；
 * 确认入库成功后由 {@code QuestionImportService} 立即移除对应条目。
 */
@Component
public class ImportPreviewCache {

    private static final Logger log = LoggerFactory.getLogger(ImportPreviewCache.class);

    private final Map<String, ImportCacheEntry> cache = new ConcurrentHashMap<>();

    /** 放入缓存并返回过期时间 */
    public LocalDateTime put(String importId, ImportCacheEntry entry) {
        entry.setExpireAt(LocalDateTime.now().plusMinutes(Constants.IMPORT_CACHE_MINUTES));
        cache.put(importId, entry);
        return entry.getExpireAt();
    }

    /** 取缓存条目；不存在或已过期返回 null（过期条目顺带移除） */
    public ImportCacheEntry get(String importId) {
        if (importId == null) {
            return null;
        }
        ImportCacheEntry entry = cache.get(importId);
        if (entry == null) {
            return null;
        }
        if (entry.isExpired(LocalDateTime.now())) {
            cache.remove(importId);
            return null;
        }
        return entry;
    }

    /** 移除缓存条目 */
    public void remove(String importId) {
        if (importId != null) {
            cache.remove(importId);
        }
    }

    /** 清理全部过期条目，返回清理条数 */
    public int cleanExpired() {
        LocalDateTime now = LocalDateTime.now();
        int removed = 0;
        Iterator<Map.Entry<String, ImportCacheEntry>> it = cache.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, ImportCacheEntry> kv = it.next();
            if (kv.getValue().isExpired(now)) {
                it.remove();
                removed++;
            }
        }
        if (removed > 0) {
            log.info("清理过期导入预览缓存 {} 条，剩余 {}", removed, cache.size());
        }
        return removed;
    }

    public int size() {
        return cache.size();
    }
}

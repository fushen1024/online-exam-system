package com.exam.dto.proctor;

import lombok.Data;

/**
 * 过期文件清理结果（docs/05 13.3）。
 * <p>
 * 删物理文件、保留数据库行（{@code deleted=1}），便于审计。
 */
@Data
public class StorageCleanResult {

    /** 扫描到的过期录屏分片数 */
    private int recordScanned;
    /** 成功清理的录屏分片数 */
    private int recordCleaned;
    /** 扫描到的过期抓拍数 */
    private int snapshotScanned;
    /** 成功清理的抓拍数 */
    private int snapshotCleaned;
    /** 释放的磁盘字节数（按数据库记录的 file_size 统计） */
    private long releasedBytes;
    /** 清理失败的条数（物理文件删除失败但仍标记删除） */
    private int failed;
}

package com.exam.mapper;

import com.exam.entity.ScreenRecord;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 录屏分片 Mapper（M4 归属）。表 screen_record。
 * <p>
 * {@code uk_paper_chunk(paper_id, chunk_index)} 唯一约束保证重复上传覆盖同一分片；
 * 过期清理<b>只删物理文件、保留数据库行</b>（置 {@code deleted=1}），便于审计。
 */
public interface ScreenRecordMapper {

    /**
     * 保存分片元信息（幂等 upsert）。
     * <p>
     * {@code (paper_id, chunk_index)} 冲突时覆盖 file_path / file_size / mime_type /
     * duration_ms / uploaded_at / expire_at，并复位 {@code deleted=0}（重新上传视为有效）。
     */
    int upsert(ScreenRecord record);

    ScreenRecord selectById(@Param("id") Long id);

    /** 某试卷全部分片，按 chunk_index 升序（教师端按序连续播放） */
    List<ScreenRecord> selectByPaperId(@Param("paperId") Long paperId);

    /** 某试卷分片数 */
    int countByPaperId(@Param("paperId") Long paperId);

    /** 过期扫描：deleted = 0 AND expire_at < now */
    List<ScreenRecord> selectExpired(@Param("now") LocalDateTime now, @Param("limit") int limit);

    /** 标记已删除（文件由 StorageUtil.deleteQuietly 物理删除） */
    int markDeleted(@Param("id") Long id);

    /** 未删除分片的总占用字节数（管理员全局概览用） */
    long sumActiveFileSize();

    /** 未删除分片总数 */
    int countActive();
}

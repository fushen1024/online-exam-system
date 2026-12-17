package com.exam.service.storage;

import com.exam.dto.proctor.MediaFileVO;
import com.exam.dto.proctor.RecordChunkResult;
import com.exam.dto.proctor.SnapshotResult;
import com.exam.dto.proctor.StorageCleanResult;
import com.exam.entity.ExamPaper;
import org.springframework.web.multipart.MultipartFile;

/**
 * 录屏分片与抓拍的存储服务（docs/05 第 13 章）。
 * <p>
 * <b>安全红线</b>：{@code storage_root} 必须在 Web 应用目录之外，
 * 禁止配成静态资源；文件读取只能经本服务的鉴权方法。
 */
public interface MediaStorageService {

    /**
     * 保存录屏分片。
     * <p>
     * 路径 {@code {storage.root}/record/{exam_id}/{paper_id}/chunk_{index}.webm}；
     * {@code (paper_id, chunk_index)} 唯一，重复上传覆盖；
     * {@code expire_at = uploaded_at + 保留天数}（取 {@code sys_config.record.retention_days}，默认 3）。
     */
    RecordChunkResult saveRecordChunk(ExamPaper paper, Integer chunkIndex, Integer durationMs, MultipartFile file);

    /**
     * 保存摄像头抓拍。
     * <p>
     * 路径 {@code {storage.root}/camera/{exam_id}/{paper_id}/snap_{timestamp}.jpg}，同样按保留天数过期。
     */
    SnapshotResult saveSnapshot(ExamPaper paper, MultipartFile file);

    /** 鉴权读取录屏分片：校验 {@code exam.teacher_id == 当前教师}，否则 403 */
    MediaFileVO loadRecord(Long teacherId, Long recordId);

    /** 鉴权读取抓拍图片：校验 {@code exam.teacher_id == 当前教师}，否则 403 */
    MediaFileVO loadSnapshot(Long teacherId, Long snapshotId);

    /**
     * 清理过期文件（docs/05 13.3）。
     * <p>
     * 查 {@code deleted=0 AND expire_at < NOW()} → 删除物理文件（文件不存在视为已删除）
     * → 置 {@code deleted=1, deleted_at=NOW()}。<b>删文件不删数据库行</b>，保留审计记录。
     */
    StorageCleanResult cleanExpired();

    /** 录屏与抓拍保留天数（默认 3） */
    int retentionDays();

    /**
     * 相对路径 → 绝对路径（已做目录越界防护）。
     * <p>
     * 仅供 Controller 在完成鉴权后读取文件内容使用。
     *
     * @throws com.exam.common.BizException 文件不存在时抛 404
     */
    java.nio.file.Path resolvePath(String relativePath);
}

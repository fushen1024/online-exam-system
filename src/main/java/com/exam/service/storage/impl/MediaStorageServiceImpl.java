package com.exam.service.storage.impl;

import com.exam.common.BizException;
import com.exam.common.Constants;
import com.exam.common.ErrorCode;
import com.exam.dto.proctor.MediaFileVO;
import com.exam.dto.proctor.RecordChunkResult;
import com.exam.dto.proctor.SnapshotResult;
import com.exam.dto.proctor.StorageCleanResult;
import com.exam.entity.CameraSnapshot;
import com.exam.entity.Exam;
import com.exam.entity.ExamPaper;
import com.exam.entity.ScreenRecord;
import com.exam.entity.SysConfig;
import com.exam.mapper.CameraSnapshotMapper;
import com.exam.mapper.ExamMapper;
import com.exam.mapper.ScreenRecordMapper;
import com.exam.mapper.SysConfigMapper;
import com.exam.service.storage.MediaStorageService;
import com.exam.util.StorageUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 录屏分片与抓拍存储实现（docs/05 第 6.5、7.3、13 章）。
 * <p>
 * <b>安全红线</b>：{@code storage_root} 必须在 Web 应用目录之外，禁止配成静态资源；
 * 文件只能经本服务的鉴权方法读取（校验 {@code exam.teacher_id == 当前教师}）。
 */
@Service
public class MediaStorageServiceImpl implements MediaStorageService {

    private static final Logger log = LoggerFactory.getLogger(MediaStorageServiceImpl.class);

    /** 保留天数配置键 */
    private static final String CFG_RETENTION_DAYS = "record.retention_days";
    /** 默认保留天数 */
    private static final int DEFAULT_RETENTION_DAYS = 3;
    /** 单次清理扫描上限（避免一次扫全表） */
    private static final int CLEAN_BATCH = 500;

    /** 录屏分片 Content-Type */
    private static final String MIME_WEBM = "video/webm;codecs=vp8";
    /** 抓拍 Content-Type */
    private static final String MIME_JPEG = "image/jpeg";

    private final StorageUtil storageUtil;
    private final ScreenRecordMapper screenRecordMapper;
    private final CameraSnapshotMapper cameraSnapshotMapper;
    private final ExamMapper examMapper;
    private final SysConfigMapper sysConfigMapper;

    @Autowired
    public MediaStorageServiceImpl(StorageUtil storageUtil,
                                   ScreenRecordMapper screenRecordMapper,
                                   CameraSnapshotMapper cameraSnapshotMapper,
                                   ExamMapper examMapper,
                                   SysConfigMapper sysConfigMapper) {
        this.storageUtil = storageUtil;
        this.screenRecordMapper = screenRecordMapper;
        this.cameraSnapshotMapper = cameraSnapshotMapper;
        this.examMapper = examMapper;
        this.sysConfigMapper = sysConfigMapper;
    }

    // ================= 写入 =================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RecordChunkResult saveRecordChunk(ExamPaper paper, Integer chunkIndex,
                                             Integer durationMs, MultipartFile file) {
        requirePaper(paper);
        if (chunkIndex == null || chunkIndex < 0) {
            throw BizException.badRequest("分片序号不合法");
        }
        if (file == null || file.isEmpty()) {
            throw BizException.badRequest("录屏分片为空");
        }
        if (file.getSize() > Constants.RECORD_CHUNK_MAX_BYTES) {
            throw BizException.badRequest("录屏分片超过 10MB 上限");
        }

        String relativePath = storageUtil.recordRelativePath(paper.getExamId(), paper.getId(), chunkIndex);
        long size = writeFile(relativePath, file, "录屏分片");

        LocalDateTime uploadedAt = LocalDateTime.now();
        LocalDateTime expireAt = uploadedAt.plusDays(retentionDays());

        ScreenRecord record = new ScreenRecord();
        record.setExamId(paper.getExamId());
        record.setPaperId(paper.getId());
        record.setStudentId(paper.getStudentId());
        record.setChunkIndex(chunkIndex);
        record.setFilePath(relativePath);
        record.setFileSize(size);
        record.setMimeType(MIME_WEBM);
        record.setDurationMs(durationMs);
        record.setUploadedAt(uploadedAt);
        record.setExpireAt(expireAt);
        // (paper_id, chunk_index) 唯一：重复上传覆盖
        screenRecordMapper.upsert(record);

        RecordChunkResult result = new RecordChunkResult();
        result.setChunkIndex(chunkIndex);
        result.setFileSize(size);
        result.setExpireAt(expireAt);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SnapshotResult saveSnapshot(ExamPaper paper, MultipartFile file) {
        requirePaper(paper);
        if (file == null || file.isEmpty()) {
            throw BizException.badRequest("抓拍图片为空");
        }
        if (file.getSize() > Constants.SNAPSHOT_MAX_BYTES) {
            throw BizException.badRequest("抓拍图片超过 2MB 上限");
        }

        LocalDateTime capturedAt = LocalDateTime.now();
        long timestamp = System.currentTimeMillis();
        String relativePath = storageUtil.snapshotRelativePath(paper.getExamId(), paper.getId(), timestamp);
        long size = writeFile(relativePath, file, "抓拍图片");

        CameraSnapshot snapshot = new CameraSnapshot();
        snapshot.setExamId(paper.getExamId());
        snapshot.setPaperId(paper.getId());
        snapshot.setStudentId(paper.getStudentId());
        snapshot.setFilePath(relativePath);
        snapshot.setFileSize(size);
        snapshot.setCapturedAt(capturedAt);
        snapshot.setExpireAt(capturedAt.plusDays(retentionDays()));
        cameraSnapshotMapper.insert(snapshot);

        SnapshotResult result = new SnapshotResult();
        result.setId(snapshot.getId());
        result.setFileSize(size);
        result.setCapturedAt(capturedAt);
        result.setExpireAt(snapshot.getExpireAt());
        return result;
    }

    // ================= 鉴权读取 =================

    @Override
    public MediaFileVO loadRecord(Long teacherId, Long recordId) {
        if (teacherId == null) {
            throw BizException.unauthorized("登录已过期，请重新登录");
        }
        if (recordId == null) {
            throw BizException.badRequest("缺少参数 id");
        }
        ScreenRecord record = screenRecordMapper.selectById(recordId);
        if (record == null) {
            throw BizException.notFound("录屏分片不存在");
        }
        // 关键：必须校验 exam.teacher_id == 当前登录教师
        requireOwnedExam(record.getExamId(), teacherId);
        if (record.getDeleted() != null && record.getDeleted() == 1) {
            throw BizException.conflict("该分片已按保留期清除，无法播放");
        }
        if (!storageUtil.exists(record.getFilePath())) {
            throw BizException.notFound("录屏文件不存在或已清除");
        }

        MediaFileVO vo = new MediaFileVO();
        vo.setId(record.getId());
        vo.setRelativePath(record.getFilePath());
        vo.setFileName("paper" + record.getPaperId() + "_chunk" + record.getChunkIndex() + ".webm");
        vo.setContentType(record.getMimeType() == null ? MIME_WEBM : record.getMimeType());
        vo.setFileSize(record.getFileSize());
        return vo;
    }

    @Override
    public MediaFileVO loadSnapshot(Long teacherId, Long snapshotId) {
        if (teacherId == null) {
            throw BizException.unauthorized("登录已过期，请重新登录");
        }
        if (snapshotId == null) {
            throw BizException.badRequest("缺少参数 id");
        }
        CameraSnapshot snapshot = cameraSnapshotMapper.selectById(snapshotId);
        if (snapshot == null) {
            throw BizException.notFound("抓拍不存在");
        }
        requireOwnedExam(snapshot.getExamId(), teacherId);
        if (snapshot.getDeleted() != null && snapshot.getDeleted() == 1) {
            throw BizException.conflict("该抓拍已按保留期清除，无法查看");
        }
        if (!storageUtil.exists(snapshot.getFilePath())) {
            throw BizException.notFound("抓拍文件不存在或已清除");
        }

        MediaFileVO vo = new MediaFileVO();
        vo.setId(snapshot.getId());
        vo.setRelativePath(snapshot.getFilePath());
        vo.setFileName("paper" + snapshot.getPaperId() + "_snap" + snapshot.getId() + ".jpg");
        vo.setContentType(MIME_JPEG);
        vo.setFileSize(snapshot.getFileSize());
        return vo;
    }

    // ================= 过期清理 =================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StorageCleanResult cleanExpired() {
        StorageCleanResult result = new StorageCleanResult();
        LocalDateTime now = LocalDateTime.now();

        // 1. 录屏分片
        List<ScreenRecord> expiredRecords = screenRecordMapper.selectExpired(now, CLEAN_BATCH);
        if (expiredRecords != null) {
            result.setRecordScanned(expiredRecords.size());
            for (ScreenRecord record : expiredRecords) {
                try {
                    // 文件不存在视为已删除
                    storageUtil.deleteQuietly(record.getFilePath());
                    // 删文件不删数据库行，保留审计记录
                    if (screenRecordMapper.markDeleted(record.getId()) > 0) {
                        result.setRecordCleaned(result.getRecordCleaned() + 1);
                        result.setReleasedBytes(result.getReleasedBytes()
                                + (record.getFileSize() == null ? 0L : record.getFileSize()));
                    }
                } catch (Exception e) {
                    result.setFailed(result.getFailed() + 1);
                    log.error("清理过期录屏分片失败 id={} path={}", record.getId(), record.getFilePath(), e);
                }
            }
        }

        // 2. 摄像头抓拍
        List<CameraSnapshot> expiredSnapshots = cameraSnapshotMapper.selectExpired(now, CLEAN_BATCH);
        if (expiredSnapshots != null) {
            result.setSnapshotScanned(expiredSnapshots.size());
            for (CameraSnapshot snapshot : expiredSnapshots) {
                try {
                    storageUtil.deleteQuietly(snapshot.getFilePath());
                    if (cameraSnapshotMapper.markDeleted(snapshot.getId()) > 0) {
                        result.setSnapshotCleaned(result.getSnapshotCleaned() + 1);
                        result.setReleasedBytes(result.getReleasedBytes()
                                + (snapshot.getFileSize() == null ? 0L : snapshot.getFileSize()));
                    }
                } catch (Exception e) {
                    result.setFailed(result.getFailed() + 1);
                    log.error("清理过期抓拍失败 id={} path={}", snapshot.getId(), snapshot.getFilePath(), e);
                }
            }
        }
        return result;
    }

    @Override
    public int retentionDays() {
        try {
            SysConfig config = sysConfigMapper.selectByKey(CFG_RETENTION_DAYS);
            if (config != null && config.getCfgValue() != null) {
                int days = Integer.parseInt(config.getCfgValue().trim());
                if (days > 0) {
                    return days;
                }
            }
        } catch (Exception e) {
            log.warn("读取 {} 失败，使用默认值 {} 天", CFG_RETENTION_DAYS, DEFAULT_RETENTION_DAYS);
        }
        return DEFAULT_RETENTION_DAYS;
    }

    // ================= 内部方法 =================

    private void requirePaper(ExamPaper paper) {
        if (paper == null || paper.getId() == null) {
            throw BizException.badRequest("试卷不存在");
        }
    }

    /** 写入磁盘；磁盘空间不足等 IO 异常记日志并返回 500 中文提示（docs/01 B-22） */
    private long writeFile(String relativePath, MultipartFile file, String label) {
        long usable = storageUtil.usableSpace();
        if (usable >= 0 && usable < file.getSize() + 1024 * 1024L) {
            log.error("{}上传失败：存储空间不足 usable={} fileSize={} path={}",
                    label, usable, file.getSize(), relativePath);
            throw new BizException(ErrorCode.SERVER_ERROR, "服务器存储空间不足，" + label + "上传失败，请联系教师");
        }
        try (InputStream in = file.getInputStream()) {
            long size = storageUtil.save(relativePath, in);
            log.debug("{}保存成功 path={} size={}", label, relativePath, size);
            return size;
        } catch (IOException e) {
            log.error("{}上传失败（磁盘写入异常）path={}", label, relativePath, e);
            throw new BizException(ErrorCode.SERVER_ERROR, "服务器磁盘写入失败，" + label + "上传失败，请联系教师");
        }
    }

    private Exam requireOwnedExam(Long examId, Long teacherId) {
        Exam exam = examMapper.selectByIdAndTeacher(examId, teacherId);
        if (exam == null) {
            throw BizException.forbidden("无权访问该考试的文件");
        }
        return exam;
    }

    /** 供 Controller 读取文件内容：解析绝对路径（StorageUtil 已做越界防护） */
    @Override
    public Path resolvePath(String relativePath) {
        Path path = storageUtil.resolve(relativePath);
        if (!Files.exists(path)) {
            throw BizException.notFound("文件不存在或已清除");
        }
        return path;
    }
}

package com.exam.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 录屏分片。表 screen_record。
 * <p>
 * 存储路径：{storage_root}/record/{exam_id}/{paper_id}/chunk_{index}.webm
 * expire_at = uploaded_at + 3 天，过期后删文件、保留记录（deleted=1）。
 */
@Data
public class ScreenRecord {

    private Long id;
    private Long examId;
    private Long paperId;
    private Long studentId;
    /** 分片序号，从 0 开始 */
    private Integer chunkIndex;
    /** 相对存储根目录的路径 */
    private String filePath;
    private Long fileSize;
    private String mimeType;
    private Integer durationMs;
    private LocalDateTime uploadedAt;
    private LocalDateTime expireAt;
    private Integer deleted;
    private LocalDateTime deletedAt;
}

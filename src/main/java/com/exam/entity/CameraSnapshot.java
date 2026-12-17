package com.exam.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 摄像头抓拍。表 camera_snapshot。
 * <p>
 * 存储路径：{storage_root}/camera/{exam_id}/{paper_id}/snap_{timestamp}.jpg
 */
@Data
public class CameraSnapshot {

    private Long id;
    private Long examId;
    private Long paperId;
    private Long studentId;
    private String filePath;
    private Long fileSize;
    private LocalDateTime capturedAt;
    private LocalDateTime expireAt;
    private Integer deleted;
    private LocalDateTime deletedAt;
}

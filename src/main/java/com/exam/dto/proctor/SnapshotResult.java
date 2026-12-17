package com.exam.dto.proctor;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 摄像头抓拍上传结果（docs/03 5.8）。
 */
@Data
public class SnapshotResult {

    private Long id;
    private Long fileSize;
    private LocalDateTime capturedAt;
    private LocalDateTime expireAt;
}

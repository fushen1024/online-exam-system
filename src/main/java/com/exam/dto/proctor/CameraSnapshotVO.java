package com.exam.dto.proctor;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 摄像头抓拍列表项（教师端）。
 */
@Data
public class CameraSnapshotVO {

    private Long id;
    private Long fileSize;
    private LocalDateTime capturedAt;
    private LocalDateTime expireAt;
    /** 是否已按期清除（文件已删除，保留审计记录） */
    private boolean deleted;
    private LocalDateTime deletedAt;
    /** 物理文件是否仍存在 */
    private boolean available;
}

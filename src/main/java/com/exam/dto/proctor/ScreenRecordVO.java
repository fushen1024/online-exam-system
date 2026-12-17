package com.exam.dto.proctor;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 录屏分片列表项（教师端）。
 */
@Data
public class ScreenRecordVO {

    private Long id;
    private Integer chunkIndex;
    private Long fileSize;
    private String mimeType;
    private Integer durationMs;
    private LocalDateTime uploadedAt;
    private LocalDateTime expireAt;
    /** 是否已按期清除（文件已删除，保留审计记录） */
    private boolean deleted;
    private LocalDateTime deletedAt;
    /** 物理文件是否仍存在（已删除的分片不可播放） */
    private boolean available;
}

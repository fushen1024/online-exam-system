package com.exam.dto.proctor;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 录屏分片上传结果（docs/03 5.7）。
 * <pre>
 * {"chunkIndex":0,"fileSize":1048576,"expireAt":"2026-12-17 19:05:00"}
 * </pre>
 */
@Data
public class RecordChunkResult {

    private Integer chunkIndex;
    private Long fileSize;
    private LocalDateTime expireAt;
}

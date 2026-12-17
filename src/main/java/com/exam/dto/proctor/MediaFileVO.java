package com.exam.dto.proctor;

import lombok.Data;

/**
 * 鉴权读取媒体文件所需的信息（docs/05 13.2）。
 * <p>
 * 文件只能经 {@code /teacher/monitor/record/{id}} 与 {@code /teacher/monitor/snapshot/{id}}
 * 读取，禁止把存储目录配成静态资源。
 */
@Data
public class MediaFileVO {

    private Long id;
    /** 相对存储根目录的路径 */
    private String relativePath;
    /** 下载文件名 */
    private String fileName;
    /** 响应 Content-Type */
    private String contentType;
    private Long fileSize;
}

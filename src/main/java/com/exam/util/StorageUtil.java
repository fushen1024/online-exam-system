package com.exam.util;

import com.exam.config.AppProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * 文件存储工具。
 * <p>
 * 目录结构：
 * <pre>
 * {storage_root}/
 * ├── record/{exam_id}/{paper_id}/chunk_{index}.webm
 * └── camera/{exam_id}/{paper_id}/snap_{timestamp}.jpg
 * </pre>
 * <b>硬性要求</b>：storage_root 必须在 Web 应用目录之外，禁止配成静态资源目录。
 */
@Component
public class StorageUtil {

    @Autowired
    private AppProperties appProperties;

    /** 存储根目录绝对路径 */
    public Path root() {
        return Paths.get(appProperties.getStorageRoot()).toAbsolutePath().normalize();
    }

    /** 录屏分片相对路径 */
    public String recordRelativePath(Long examId, Long paperId, int chunkIndex) {
        return "record/" + examId + "/" + paperId + "/chunk_" + chunkIndex + ".webm";
    }

    /** 抓拍相对路径 */
    public String snapshotRelativePath(Long examId, Long paperId, long timestamp) {
        return "camera/" + examId + "/" + paperId + "/snap_" + timestamp + ".jpg";
    }

    /** 相对路径 → 绝对路径 */
    public Path resolve(String relativePath) {
        Path path = root().resolve(relativePath).normalize();
        if (!path.startsWith(root())) {
            throw new IllegalArgumentException("非法的存储路径");
        }
        return path;
    }

    /** 保存输入流到指定相对路径，返回写入的字节数 */
    public long save(String relativePath, InputStream in) throws IOException {
        Path target = resolve(relativePath);
        Files.createDirectories(target.getParent());
        Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        return Files.size(target);
    }

    /** 删除物理文件，文件不存在视为已删除 */
    public boolean deleteQuietly(String relativePath) {
        try {
            Path target = resolve(relativePath);
            return Files.deleteIfExists(target);
        } catch (Exception e) {
            return false;
        }
    }

    public boolean exists(String relativePath) {
        try {
            return Files.exists(resolve(relativePath));
        } catch (Exception e) {
            return false;
        }
    }

    /** 启动时确保根目录存在且可写 */
    public void ensureRoot() {
        try {
            Path root = root();
            Files.createDirectories(root);
            if (!Files.isWritable(root)) {
                throw new IllegalStateException("存储目录不可写：" + root);
            }
        } catch (IOException e) {
            throw new IllegalStateException("无法创建存储目录：" + appProperties.getStorageRoot(), e);
        }
    }

    /** 存储根目录可用空间（字节） */
    public long usableSpace() {
        try {
            return Files.getFileStore(root()).getUsableSpace();
        } catch (Exception e) {
            return -1L;
        }
    }
}

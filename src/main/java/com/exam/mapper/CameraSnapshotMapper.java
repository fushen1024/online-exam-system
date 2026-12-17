package com.exam.mapper;

import com.exam.entity.CameraSnapshot;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 摄像头抓拍 Mapper（M4 归属）。表 camera_snapshot。
 * <p>
 * 过期清理<b>只删物理文件、保留数据库行</b>（置 {@code deleted=1}）。
 */
public interface CameraSnapshotMapper {

    /** 保存一张抓拍元信息，返回影响行数 */
    int insert(CameraSnapshot snapshot);

    CameraSnapshot selectById(@Param("id") Long id);

    /** 某试卷全部抓拍，按 captured_at 升序 */
    List<CameraSnapshot> selectByPaperId(@Param("paperId") Long paperId);

    /** 某试卷抓拍数 */
    int countByPaperId(@Param("paperId") Long paperId);

    /** 过期扫描：deleted = 0 AND expire_at < now */
    List<CameraSnapshot> selectExpired(@Param("now") LocalDateTime now, @Param("limit") int limit);

    /** 标记已删除 */
    int markDeleted(@Param("id") Long id);
}

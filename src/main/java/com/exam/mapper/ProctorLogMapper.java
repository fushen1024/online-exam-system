package com.exam.mapper;

import com.exam.entity.ProctorLog;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 监考日志 Mapper（M4 归属）。表 proctor_log。
 * <p>
 * 日志<b>只追加，不修改不删除</b>；时间以服务端 {@code created_at} 为准，
 * 同时保留前端上报的 {@code client_time} 用于比对时钟异常。
 */
public interface ProctorLogMapper {

    /** 追加一条监考日志，返回影响行数 */
    int insert(ProctorLog log);

    /** 某试卷全部监考日志（时间线，按 created_at 升序） */
    List<ProctorLog> selectByPaperId(@Param("paperId") Long paperId);

    /** 某试卷异常事件条数（看板告警统计用） */
    int countAbnormal(@Param("paperId") Long paperId);

    /** 某试卷指定事件类型的条数 */
    int countByType(@Param("paperId") Long paperId, @Param("eventType") String eventType);

    /**
     * 试卷尚未生成时（paper_id = 0）的最新一条定位放行留痕。
     * <p>
     * 日志只追加不修改，因此「是否放行」以最新一条记录的 detail 为准。
     */
    ProctorLog selectLatestBypassMarker(@Param("examId") Long examId,
                                        @Param("studentId") Long studentId);
}

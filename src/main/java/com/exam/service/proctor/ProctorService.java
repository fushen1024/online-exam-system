package com.exam.service.proctor;

import com.exam.dto.proctor.CameraSnapshotVO;
import com.exam.dto.proctor.MonitorBoardVO;
import com.exam.dto.proctor.ProctorEventRequest;
import com.exam.dto.proctor.ProctorEventResult;
import com.exam.dto.proctor.ProctorLogVO;
import com.exam.dto.proctor.ProctorStatusVO;
import com.exam.dto.proctor.ScreenRecordVO;
import com.exam.entity.Exam;

import java.util.List;

/**
 * 监考服务（docs/05 第 5、11、12 章）。
 * <p>
 * <b>核心原则</b>：判定权在服务端。前端只上报单次事件，绝不上传累计次数；
 * 切屏次数由服务端 {@code exam_paper.switch_count = switch_count + 1} 累加，
 * 达上限即在事务内强制交卷。
 */
public interface ProctorService {

    // ================= 学生端 =================

    /**
     * 上报监考事件。
     * <ul>
     *   <li>{@code eventType} 合法性由 {@code ProctorEvent.isValid} 校验</li>
     *   <li>切屏类事件（{@code ProctorEvent.countsAsSwitch}）由服务端累加并与上限比较</li>
     *   <li>达上限 → 事务内调用 {@code PaperSubmitService.submit(paperId, SWITCH_LIMIT)}</li>
     *   <li>每次都写 {@code proctor_log}（服务端 {@code created_at} 为准，保留 {@code client_time}）</li>
     * </ul>
     */
    ProctorEventResult reportEvent(Long studentId, ProctorEventRequest request);

    /** 轮询服务端状态（每 15 秒），用于接收强制交卷指令 */
    ProctorStatusVO getStatus(Long studentId, Long paperId);

    /**
     * 追加一条监考日志（只追加，不修改不删除）。
     *
     * @param clientTimeMs 前端上报的毫秒时间戳，可为 null
     */
    void log(Long examId, Long paperId, Long studentId, String eventType, String detail, Long clientTimeMs);

    /**
     * 试卷尚未生成时，教师是否已对该学生放行定位。
     * <p>
     * 放行留痕写在 {@code proctor_log}（{@code paper_id = 0}，detail 含 examId / studentId）。
     */
    boolean hasBypassMarker(Long examId, Long studentId);

    // ================= 教师端 =================

    /** 校验考试归属当前教师，不存在或越权抛 404 */
    Exam requireOwnedExam(Long teacherId, Long examId);

    /** 监考看板数据（每 10 秒轮询），remainingSeconds 由服务端计算 */
    MonitorBoardVO getBoard(Long teacherId, Long examId);

    /** 某学生监考日志时间线 */
    List<ProctorLogVO> listLogs(Long teacherId, Long paperId);

    /** 某学生录屏分片列表（按 chunk_index 升序） */
    List<ScreenRecordVO> listRecords(Long teacherId, Long paperId);

    /** 某学生摄像头抓拍列表（按 captured_at 升序） */
    List<CameraSnapshotVO> listSnapshots(Long teacherId, Long paperId);

    /** 教师手动强制交卷（submit_type = TEACHER_FORCE，写 TEACHER_FORCE 日志） */
    void forceSubmit(Long teacherId, Long paperId);

    /**
     * 定位放行（置 {@code location_bypass = 1}，写 {@code LOCATION_BYPASS} 日志）。
     * <p>
     * {@code paperId} 为 null 时表示该学生尚未生成试卷实例，此时只写放行留痕，
     * 待学生开始考试时由 {@code StudentExamService} 落库到 {@code exam_paper}。
     */
    void locationBypass(Long teacherId, Long examId, Long paperId, Long studentId, boolean bypass);
}

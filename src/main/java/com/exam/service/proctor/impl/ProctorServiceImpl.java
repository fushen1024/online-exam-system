package com.exam.service.proctor.impl;

import com.exam.common.BizException;
import com.exam.common.PaperStatus;
import com.exam.common.PaperDeadline;
import com.exam.common.ProctorEvent;
import com.exam.dto.proctor.CameraSnapshotVO;
import com.exam.dto.proctor.MonitorBoardVO;
import com.exam.dto.proctor.MonitorStudentVO;
import com.exam.dto.proctor.MonitorSummaryVO;
import com.exam.dto.proctor.ProctorEventRequest;
import com.exam.dto.proctor.ProctorEventResult;
import com.exam.dto.proctor.ProctorLogVO;
import com.exam.dto.proctor.ProctorStatusVO;
import com.exam.dto.proctor.ScreenRecordVO;
import com.exam.entity.CameraSnapshot;
import com.exam.entity.Exam;
import com.exam.entity.ExamPaper;
import com.exam.entity.ProctorLog;
import com.exam.entity.ScreenRecord;
import com.exam.mapper.CameraSnapshotMapper;
import com.exam.mapper.ClassQueryMapper;
import com.exam.mapper.ExamMapper;
import com.exam.mapper.ExamPaperMapper;
import com.exam.mapper.ProctorLogMapper;
import com.exam.mapper.ScreenRecordMapper;
import com.exam.service.paper.PaperSubmitService;
import com.exam.service.proctor.ProctorService;
import com.exam.util.StorageUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * 监考服务实现（docs/05 第 5、11、12 章）。
 * <p>
 * <b>判定权在服务端</b>：前端只上报单次事件，切屏次数由 {@code switch_count + 1} 累加；
 * 达上限在<b>同一事务内</b>强制交卷（与主动交卷共用 {@link PaperSubmitService#submit}）。
 */
@Service
public class ProctorServiceImpl implements ProctorService {

    private static final Logger log = LoggerFactory.getLogger(ProctorServiceImpl.class);

    /** 日志 detail 最大长度（与表结构 varchar(500) 一致） */
    private static final int MAX_DETAIL = 500;
    /** 超过该分钟数无活动视为失联（docs/05 11.4） */
    private static final long IDLE_MINUTES = 2;

    /** 告警等级 */
    private static final String ALERT_NORMAL = "NORMAL";
    private static final String ALERT_WARN = "WARN";
    private static final String ALERT_DANGER = "DANGER";

    private final ExamMapper examMapper;
    private final ExamPaperMapper examPaperMapper;
    private final ProctorLogMapper proctorLogMapper;
    private final ScreenRecordMapper screenRecordMapper;
    private final CameraSnapshotMapper cameraSnapshotMapper;
    private final ClassQueryMapper classQueryMapper;
    private final PaperSubmitService paperSubmitService;
    private final StorageUtil storageUtil;

    @Autowired
    public ProctorServiceImpl(ExamMapper examMapper,
                              ExamPaperMapper examPaperMapper,
                              ProctorLogMapper proctorLogMapper,
                              ScreenRecordMapper screenRecordMapper,
                              CameraSnapshotMapper cameraSnapshotMapper,
                              ClassQueryMapper classQueryMapper,
                              PaperSubmitService paperSubmitService,
                              StorageUtil storageUtil) {
        this.examMapper = examMapper;
        this.examPaperMapper = examPaperMapper;
        this.proctorLogMapper = proctorLogMapper;
        this.screenRecordMapper = screenRecordMapper;
        this.cameraSnapshotMapper = cameraSnapshotMapper;
        this.classQueryMapper = classQueryMapper;
        this.paperSubmitService = paperSubmitService;
        this.storageUtil = storageUtil;
    }

    // ================= 学生端：事件上报 =================

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public ProctorEventResult reportEvent(Long studentId, ProctorEventRequest request) {
        if (studentId == null) {
            throw BizException.unauthorized("登录已过期，请重新登录");
        }
        if (request == null || request.getPaperId() == null) {
            throw BizException.badRequest("缺少参数 paperId");
        }
        String eventType = request.getEventType() == null ? "" : request.getEventType().trim().toUpperCase();
        if (!ProctorEvent.isValid(eventType)) {
            throw BizException.badRequest("非法的监考事件类型：" + request.getEventType());
        }

        ExamPaper paper = examPaperMapper.selectById(request.getPaperId());
        if (paper == null) {
            throw BizException.notFound("试卷不存在");
        }
        if (!studentId.equals(paper.getStudentId())) {
            throw BizException.forbidden("无权访问该试卷");
        }
        Exam exam = requireExamInternal(paper.getExamId());
        int switchLimit = exam.getMaxSwitchCount() == null ? 3 : exam.getMaxSwitchCount();

        // 已交卷：只记录事件，不再生效
        boolean inProgress = PaperStatus.IN_PROGRESS.equals(paper.getStatus());

        // 1. 写日志（服务端 created_at 为准，同时保留 client_time）
        log(paper.getExamId(), paper.getId(), studentId, eventType,
                request.getDetail(), request.getClientTime());

        // 2. 服务端累加计数
        if (inProgress) {
            if (ProctorEvent.EXIT_FULLSCREEN.equals(eventType)) {
                examPaperMapper.incrementFullscreenExitCount(paper.getId());
            }
            if (ProctorEvent.MULTI_TAB.equals(eventType)) {
                examPaperMapper.incrementMultiTabCount(paper.getId());
            }
            if (ProctorEvent.countsAsSwitch(eventType)) {
                examPaperMapper.incrementSwitchCount(paper.getId());
            }
        }

        // 3. 读回最新计数并与上限比较
        ExamPaper latest = examPaperMapper.selectById(paper.getId());
        int switchCount = latest == null || latest.getSwitchCount() == null ? 0 : latest.getSwitchCount();
        boolean forceSubmitted = latest != null && PaperStatus.FORCE_SUBMITTED.equals(latest.getStatus());
        String submitType = latest == null ? null : latest.getSubmitType();

        if (inProgress && latest != null && switchCount >= switchLimit) {
            // 4. 达上限 → 事务内强制交卷（与主动交卷共用同一方法，条件更新保证只有一方生效）
            ExamPaper submitted = paperSubmitService.submit(paper.getId(), PaperStatus.SUBMIT_SWITCH_LIMIT);
            forceSubmitted = true;
            submitType = submitted == null ? PaperStatus.SUBMIT_SWITCH_LIMIT : submitted.getSubmitType();
            switchCount = submitted == null ? switchCount
                    : (submitted.getSwitchCount() == null ? switchCount : submitted.getSwitchCount());
            log.warn("切屏达上限，强制交卷 paperId={} studentId={} switchCount={} limit={}",
                    paper.getId(), studentId, switchCount, switchLimit);
        }

        ProctorEventResult result = new ProctorEventResult();
        result.setSwitchCount(switchCount);
        result.setSwitchLimit(switchLimit);
        result.setForceSubmitted(forceSubmitted);
        result.setSubmitType(submitType);
        result.setStatus(latest == null ? null : latest.getStatus());
        return result;
    }

    // ================= 学生端：状态轮询 =================

    @Override
    public ProctorStatusVO getStatus(Long studentId, Long paperId) {
        if (studentId == null) {
            throw BizException.unauthorized("登录已过期，请重新登录");
        }
        ExamPaper paper = examPaperMapper.selectById(paperId);
        if (paper == null) {
            throw BizException.notFound("试卷不存在");
        }
        if (!studentId.equals(paper.getStudentId())) {
            throw BizException.forbidden("无权访问该试卷");
        }
        Exam exam = requireExamInternal(paper.getExamId());

        LocalDateTime now = LocalDateTime.now();
        String reason = PaperDeadline.automaticReason(paper.getDeadlineAt(), exam.getEndTime(), now);
        if (paper.isInProgress() && reason != null) {
            ExamPaper settled = paperSubmitService.submit(paperId, reason);
            if (settled != null) paper = settled;
        }

        ProctorStatusVO vo = new ProctorStatusVO();
        vo.setStatus(paper.getStatus());
        vo.setSwitchCount(paper.getSwitchCount());
        vo.setSwitchLimit(exam.getMaxSwitchCount());
        vo.setRemainingSeconds(paper.isInProgress()
                ? remainingSeconds(PaperDeadline.effective(paper.getDeadlineAt(), exam.getEndTime()), now) : 0L);
        vo.setForceSubmitted(PaperStatus.FORCE_SUBMITTED.equals(paper.getStatus()));
        vo.setSubmitType(paper.getSubmitType());
        vo.setTeacherForced(PaperStatus.SUBMIT_TEACHER_FORCE.equals(paper.getSubmitType()));
        return vo;
    }

    // ================= 日志 =================

    @Override
    public void log(Long examId, Long paperId, Long studentId, String eventType, String detail, Long clientTimeMs) {
        ProctorLog entry = new ProctorLog();
        entry.setExamId(examId);
        entry.setPaperId(paperId == null ? 0L : paperId);
        entry.setStudentId(studentId);
        entry.setEventType(eventType);
        entry.setDetail(truncate(detail));
        entry.setClientTime(toLocalDateTime(clientTimeMs));
        proctorLogMapper.insert(entry);
    }

    @Override
    public boolean hasBypassMarker(Long examId, Long studentId) {
        if (examId == null || studentId == null) {
            return false;
        }
        ProctorLog latest = proctorLogMapper.selectLatestBypassMarker(examId, studentId);
        if (latest == null || latest.getDetail() == null) {
            return false;
        }
        // 日志只追加，因此「是否放行」以最新一条 detail 中的 bypass 标记为准
        return latest.getDetail().contains("\"bypass\":true");
    }

    // ================= 教师端 =================

    @Override
    public Exam requireOwnedExam(Long teacherId, Long examId) {
        if (teacherId == null) {
            throw BizException.unauthorized("登录已过期，请重新登录");
        }
        if (examId == null) {
            throw BizException.badRequest("考试 ID 不能为空");
        }
        Exam exam = examMapper.selectByIdAndTeacher(examId, teacherId);
        if (exam == null) {
            throw BizException.notFound("考试不存在或无权访问");
        }
        return exam;
    }

    @Override
    public MonitorBoardVO getBoard(Long teacherId, Long examId) {
        Exam exam = requireOwnedExam(teacherId, examId);
        LocalDateTime now = LocalDateTime.now();

        MonitorBoardVO board = new MonitorBoardVO();
        board.setExamId(exam.getId());
        board.setExamTitle(exam.getTitle());
        board.setClassName(exam.getClassName());
        board.setExamStatus(exam.getStatus());
        board.setExamStatusLabel(com.exam.common.ExamStatus.label(exam.getStatus()));
        board.setStartTime(exam.getStartTime());
        board.setEndTime(exam.getEndTime());
        board.setDurationMinutes(exam.getDurationMinutes());
        board.setMaxSwitchCount(exam.getMaxSwitchCount());
        board.setNeedRecord(exam.isRecordRequired());
        board.setNeedCamera(exam.isCameraRequired());
        board.setServerNow(now);

        List<ExamPaper> papers = examPaperMapper.selectByExamId(examId);
        MonitorSummaryVO summary = new MonitorSummaryVO();

        // 班级全部学生（含尚未开考的）——这样卡在定位环节的学生也能出现在看板上被放行
        List<com.exam.entity.SysUser> classStudents =
                classQueryMapper.selectStudentsByClass(exam.getClassId());
        summary.setTotal(classStudents == null ? 0 : classStudents.size());

        // 学生ID -> 试卷，便于把未开考学生补齐
        java.util.Map<Long, ExamPaper> paperByStudent = new java.util.HashMap<>();
        if (papers != null) {
            for (ExamPaper paper : papers) {
                paperByStudent.put(paper.getStudentId(), paper);
            }
        }

        List<MonitorStudentVO> students = new ArrayList<>(summary.getTotal());
        if (classStudents != null) {
            for (com.exam.entity.SysUser u : classStudents) {
                ExamPaper paper = paperByStudent.get(u.getId());
                if (paper != null) {
                    students.add(toMonitorStudent(exam, paper, now));
                } else {
                    // 未开考：补一条 NOT_STARTED 记录，带上学号姓名与放行留痕状态
                    students.add(toNotStartedStudent(exam, u));
                }
            }
        }

        int inProgress = 0;
        int submitted = 0;
        int forceSubmitted = 0;
        int notStarted = 0;
        for (MonitorStudentVO vo : students) {
            if (PaperStatus.IN_PROGRESS.equals(vo.getStatus())) {
                inProgress++;
            } else if (PaperStatus.SUBMITTED.equals(vo.getStatus())) {
                submitted++;
            } else if (PaperStatus.FORCE_SUBMITTED.equals(vo.getStatus())) {
                forceSubmitted++;
            } else {
                notStarted++;
            }
        }
        summary.setInProgress(inProgress);
        summary.setSubmitted(submitted);
        summary.setForceSubmitted(forceSubmitted);
        summary.setNotStarted(notStarted);

        board.setSummary(summary);
        board.setStudents(students);
        return board;
    }

    @Override
    public List<ProctorLogVO> listLogs(Long teacherId, Long paperId) {
        ExamPaper paper = requireOwnedPaper(teacherId, paperId);
        List<ProctorLog> logs = proctorLogMapper.selectByPaperId(paper.getId());
        List<ProctorLogVO> vos = new ArrayList<>(logs == null ? 0 : logs.size());
        if (logs != null) {
            for (ProctorLog entry : logs) {
                ProctorLogVO vo = new ProctorLogVO();
                vo.setId(entry.getId());
                vo.setEventType(entry.getEventType());
                vo.setEventLabel(ProctorEvent.label(entry.getEventType()));
                vo.setAbnormal(ProctorEvent.isAbnormal(entry.getEventType()));
                vo.setDetail(entry.getDetail());
                vo.setClientTime(entry.getClientTime());
                vo.setCreatedAt(entry.getCreatedAt());
                vo.setStudentNo(entry.getStudentNo());
                vo.setRealName(entry.getRealName());
                vos.add(vo);
            }
        }
        return vos;
    }

    @Override
    public List<ScreenRecordVO> listRecords(Long teacherId, Long paperId) {
        ExamPaper paper = requireOwnedPaper(teacherId, paperId);
        List<ScreenRecord> records = screenRecordMapper.selectByPaperId(paper.getId());
        List<ScreenRecordVO> vos = new ArrayList<>(records == null ? 0 : records.size());
        if (records != null) {
            for (ScreenRecord record : records) {
                ScreenRecordVO vo = new ScreenRecordVO();
                vo.setId(record.getId());
                vo.setChunkIndex(record.getChunkIndex());
                vo.setFileSize(record.getFileSize());
                vo.setMimeType(record.getMimeType());
                vo.setDurationMs(record.getDurationMs());
                vo.setUploadedAt(record.getUploadedAt());
                vo.setExpireAt(record.getExpireAt());
                vo.setDeleted(record.getDeleted() != null && record.getDeleted() == 1);
                vo.setDeletedAt(record.getDeletedAt());
                vo.setAvailable(!vo.isDeleted() && storageUtil.exists(record.getFilePath()));
                vos.add(vo);
            }
        }
        return vos;
    }

    @Override
    public List<CameraSnapshotVO> listSnapshots(Long teacherId, Long paperId) {
        ExamPaper paper = requireOwnedPaper(teacherId, paperId);
        List<CameraSnapshot> snapshots = cameraSnapshotMapper.selectByPaperId(paper.getId());
        List<CameraSnapshotVO> vos = new ArrayList<>(snapshots == null ? 0 : snapshots.size());
        if (snapshots != null) {
            for (CameraSnapshot snapshot : snapshots) {
                CameraSnapshotVO vo = new CameraSnapshotVO();
                vo.setId(snapshot.getId());
                vo.setFileSize(snapshot.getFileSize());
                vo.setCapturedAt(snapshot.getCapturedAt());
                vo.setExpireAt(snapshot.getExpireAt());
                vo.setDeleted(snapshot.getDeleted() != null && snapshot.getDeleted() == 1);
                vo.setDeletedAt(snapshot.getDeletedAt());
                vo.setAvailable(!vo.isDeleted() && storageUtil.exists(snapshot.getFilePath()));
                vos.add(vo);
            }
        }
        return vos;
    }

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public void forceSubmit(Long teacherId, Long paperId) {
        ExamPaper paper = requireOwnedPaper(teacherId, paperId);
        if (PaperStatus.isSubmitted(paper.getStatus())) {
            throw BizException.conflict("该学生已交卷，无需强制交卷");
        }
        log(paper.getExamId(), paper.getId(), paper.getStudentId(),
                ProctorEvent.TEACHER_FORCE, "{\"operator\":\"TEACHER\"}", null);
        paperSubmitService.submit(paper.getId(), PaperStatus.SUBMIT_TEACHER_FORCE);
        log.info("教师手动强制交卷 paperId={} teacherId={}", paperId, teacherId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void locationBypass(Long teacherId, Long examId, Long paperId, Long studentId, boolean bypass) {
        String detail = "{\"bypass\":" + bypass + ",\"operator\":\"TEACHER\"}";
        if (paperId != null) {
            ExamPaper paper = requireOwnedPaper(teacherId, paperId);
            examPaperMapper.updateLocationBypass(paper.getId(), bypass ? 1 : 0);
            log(paper.getExamId(), paper.getId(), paper.getStudentId(),
                    ProctorEvent.LOCATION_BYPASS, detail, null);
            log.info("教师定位放行 paperId={} bypass={} teacherId={}", paperId, bypass, teacherId);
            return;
        }
        // 试卷尚未生成：仅写放行留痕，待学生开始考试时落库
        if (examId == null || studentId == null) {
            throw BizException.badRequest("缺少参数 examId 或 studentId");
        }
        Exam exam = requireOwnedExam(teacherId, examId);
        if (classQueryMapper.isMember(exam.getClassId(), studentId) <= 0) {
            throw BizException.badRequest("该学生不在考试所在班级中");
        }
        log(examId, 0L, studentId, ProctorEvent.LOCATION_BYPASS, detail, null);
        log.info("教师定位放行（试卷未生成） examId={} studentId={} bypass={} teacherId={}",
                examId, studentId, bypass, teacherId);
    }

    // ================= 内部方法 =================

    /** 校验试卷所属考试归属当前教师 */
    private ExamPaper requireOwnedPaper(Long teacherId, Long paperId) {
        if (teacherId == null) {
            throw BizException.unauthorized("登录已过期，请重新登录");
        }
        if (paperId == null) {
            throw BizException.badRequest("缺少参数 paperId");
        }
        ExamPaper paper = examPaperMapper.selectById(paperId);
        if (paper == null) {
            throw BizException.notFound("试卷不存在");
        }
        // 关键：必须校验 exam.teacher_id == 当前登录教师
        Exam exam = examMapper.selectByIdAndTeacher(paper.getExamId(), teacherId);
        if (exam == null) {
            throw BizException.forbidden("无权访问该考试的监考数据");
        }
        return paper;
    }

    private Exam requireExamInternal(Long examId) {
        Exam exam = examMapper.selectById(examId);
        if (exam == null) {
            throw BizException.notFound("考试不存在");
        }
        return exam;
    }

    /**
     * 构造「未开考」学生行：学生尚未生成试卷实例（例如卡在定位校验环节），
     * 此时看板也要能看到他，教师才能为其做定位放行。
     */
    private MonitorStudentVO toNotStartedStudent(Exam exam, com.exam.entity.SysUser user) {
        MonitorStudentVO vo = new MonitorStudentVO();
        vo.setPaperId(null);
        vo.setStudentId(user.getId());
        vo.setStudentNo(user.getStudentNo() != null ? user.getStudentNo() : user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setStatus("NOT_STARTED");
        vo.setStatusLabel("未进入");
        // 定位放行留痕（试卷未生成时写在 proctor_log，paper_id=0）
        vo.setLocationBypass(hasBypassMarker(exam.getId(), user.getId()));
        vo.setRemainingSeconds(0L);
        vo.setSwitchCount(0);
        vo.setSwitchLimit(exam.getMaxSwitchCount());
        vo.setFullscreenExitCount(0);
        vo.setMultiTabCount(0);
        vo.setAbnormalCount(0);
        vo.setSwitchAlert(ALERT_NORMAL);
        vo.setAlertLevel(ALERT_NORMAL);
        return vo;
    }

    private MonitorStudentVO toMonitorStudent(Exam exam, ExamPaper paper, LocalDateTime now) {
        MonitorStudentVO vo = new MonitorStudentVO();
        vo.setPaperId(paper.getId());
        vo.setStudentId(paper.getStudentId());
        vo.setStudentNo(paper.getStudentNo());
        vo.setRealName(paper.getRealName());
        vo.setStatus(paper.getStatus());
        vo.setStatusLabel(PaperStatus.label(paper.getStatus()));
        vo.setStartedAt(paper.getStartedAt());
        vo.setDeadlineAt(paper.getDeadlineAt());
        vo.setSubmittedAt(paper.getSubmittedAt());
        vo.setSubmitType(paper.getSubmitType());
        vo.setSubmitTypeLabel(PaperStatus.submitTypeLabel(paper.getSubmitType()));
        vo.setAnsweredCount(paper.getAnsweredCount());
        vo.setTotalCount(paper.getTotalCount());
        vo.setSwitchCount(paper.getSwitchCount());
        vo.setSwitchLimit(exam.getMaxSwitchCount());
        vo.setFullscreenExitCount(paper.getFullscreenExitCount());
        vo.setMultiTabCount(paper.getMultiTabCount());
        vo.setLocationPassed(paper.getLocationPassed() == null ? null : paper.getLocationPassed() == 1);
        vo.setLocationDistance(toDouble(paper.getLocationDistance()));
        vo.setLocationAccuracy(toDouble(paper.getLocationAccuracy()));
        vo.setLocationBypass(paper.isLocationBypassed());
        vo.setRecordEnabled(paper.getRecordEnabled() != null && paper.getRecordEnabled() == 1);
        vo.setCameraEnabled(paper.getCameraEnabled() != null && paper.getCameraEnabled() == 1);
        vo.setAbnormalCount(paper.getAbnormalCount());
        vo.setLastActiveAt(paper.getLastActiveAt());

        boolean inProgress = PaperStatus.IN_PROGRESS.equals(paper.getStatus());
        vo.setRemainingSeconds(inProgress
                ? remainingSeconds(PaperDeadline.effective(paper.getDeadlineAt(), exam.getEndTime()), now) : 0L);

        // 告警：切屏 = 上限-1 标黄；≥ 上限标红
        int limit = exam.getMaxSwitchCount() == null ? 3 : exam.getMaxSwitchCount();
        int switchCount = paper.getSwitchCount() == null ? 0 : paper.getSwitchCount();
        String switchAlert = ALERT_NORMAL;
        if (switchCount >= limit) {
            switchAlert = ALERT_DANGER;
        } else if (switchCount == limit - 1) {
            switchAlert = ALERT_WARN;
        }
        vo.setSwitchAlert(switchAlert);

        // 超过 2 分钟无活动标红（仅作答中）
        LocalDateTime lastActive = paper.getLastActiveAt() == null ? paper.getStartedAt() : paper.getLastActiveAt();
        boolean idle = inProgress && lastActive != null
                && Duration.between(lastActive, now).toMinutes() >= IDLE_MINUTES;
        vo.setIdleAlert(idle);

        // 录屏 / 摄像头未启动标红（仅考试要求且作答中）
        boolean deviceAlert = inProgress
                && ((exam.isRecordRequired() && !vo.isRecordEnabled())
                    || (exam.isCameraRequired() && !vo.isCameraEnabled()));
        vo.setDeviceAlert(deviceAlert);

        String level = ALERT_NORMAL;
        if (ALERT_DANGER.equals(switchAlert) || idle || deviceAlert) {
            level = ALERT_DANGER;
        } else if (ALERT_WARN.equals(switchAlert)) {
            level = ALERT_WARN;
        }
        vo.setAlertLevel(level);
        return vo;
    }

    /** 剩余秒数（服务端计算，前端不做计时） */
    private static long remainingSeconds(LocalDateTime deadlineAt, LocalDateTime now) {
        if (deadlineAt == null) {
            return 0L;
        }
        return Math.max(Duration.between(now, deadlineAt).getSeconds(), 0L);
    }

    private static String truncate(String detail) {
        if (detail == null) {
            return null;
        }
        String trimmed = detail.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed.length() > MAX_DETAIL ? trimmed.substring(0, MAX_DETAIL) : trimmed;
    }

    private static LocalDateTime toLocalDateTime(Long epochMillis) {
        if (epochMillis == null || epochMillis <= 0) {
            return null;
        }
        try {
            return LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), ZoneId.systemDefault());
        } catch (Exception e) {
            return null;
        }
    }

    private static Double toDouble(BigDecimal value) {
        return value == null ? null : value.doubleValue();
    }
}

package com.exam.service.studentexam.impl;

import com.exam.common.AnswerForm;
import com.exam.common.BizException;
import com.exam.common.Constants;
import com.exam.common.ExamStatus;
import com.exam.common.JacksonObjectMapperFactory;
import com.exam.common.PaperStatus;
import com.exam.common.PaperDeadline;
import com.exam.common.ProctorEvent;
import com.exam.common.WebUtil;
import com.exam.dto.exam.OptionSnapshotDto;
import com.exam.dto.studentexam.ExamCheckVO;
import com.exam.dto.studentexam.ExamResultVO;
import com.exam.dto.studentexam.ExamStartResult;
import com.exam.dto.studentexam.LocationCheckResult;
import com.exam.dto.studentexam.PaperQuestionVO;
import com.exam.dto.studentexam.PaperVO;
import com.exam.dto.studentexam.SaveAnswerRequest;
import com.exam.dto.studentexam.SaveAnswerResult;
import com.exam.dto.studentexam.StudentExamListVO;
import com.exam.dto.studentexam.StudentExamVO;
import com.exam.dto.studentexam.SubmitResult;
import com.exam.entity.Exam;
import com.exam.entity.ExamAnswer;
import com.exam.entity.ExamPaper;
import com.exam.entity.ExamPaperQuestion;
import com.exam.mapper.ClassQueryMapper;
import com.exam.mapper.ExamAnswerMapper;
import com.exam.mapper.ExamMapper;
import com.exam.mapper.ExamPaperMapper;
import com.exam.mapper.ExamPaperQuestionMapper;
import com.exam.service.paper.PaperGenerateService;
import com.exam.service.paper.PaperSubmitService;
import com.exam.service.proctor.ProctorService;
import com.exam.service.studentexam.StudentExamService;
import com.exam.util.DateUtil;
import com.exam.util.GeoUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import javax.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 学生端作答服务实现（F-93 ~ F-99、docs/04 第 5~6 章）。
 * <p>
 * <b>不变量</b>：
 * <ul>
 *   <li>所有查询带 {@code studentId} 条件，越权抛 403</li>
 *   <li>学生端题目只来自 {@code ExamPaperQuestionMapper.selectForStudent}，不含答案类字段</li>
 *   <li>计时以 {@code exam_paper.deadline_at} 为准，前端无法篡改</li>
 *   <li>交卷统一走 {@link PaperSubmitService}，条件更新保证只有一方生效</li>
 * </ul>
 */
@Service
public class StudentExamServiceImpl implements StudentExamService {

    private static final Logger log = LoggerFactory.getLogger(StudentExamServiceImpl.class);

    /** Session 中暂存「试卷尚未生成」时的定位结果的前缀 */
    private static final String SESSION_LOCATION_PREFIX = "EXAM_LOCATION_";

    /** 定位原因 */
    private static final String REASON_OK = "OK";
    private static final String REASON_OUT_OF_RANGE = "OUT_OF_RANGE";
    private static final String REASON_LOW_ACCURACY = "LOW_ACCURACY";
    private static final String REASON_EXAM_NOT_OPEN = "EXAM_NOT_OPEN";
    private static final String REASON_BYPASSED = "BYPASSED";

    /** 定位精度不足事件（不在 ProctorEvent 枚举内，不计入异常事件，仅留痕） */
    private static final String EVENT_LOCATION_LOW_ACCURACY = "LOCATION_LOW_ACCURACY";

    /** 主观题作答最大长度 */
    private static final int MAX_ANSWER_TEXT = 5000;
    /** 客观题作答最大长度 */
    private static final int MAX_ANSWER_CHOICE = 50;

    /** 分栏 */
    private static final String BUCKET_PENDING = "PENDING";
    private static final String BUCKET_ONGOING = "ONGOING";
    private static final String BUCKET_FINISHED = "FINISHED";

    private final ExamMapper examMapper;
    private final ExamPaperMapper examPaperMapper;
    private final ExamPaperQuestionMapper examPaperQuestionMapper;
    private final ExamAnswerMapper examAnswerMapper;
    private final ClassQueryMapper classQueryMapper;
    private final PaperGenerateService paperGenerateService;
    private final PaperSubmitService paperSubmitService;
    private final ProctorService proctorService;

    @Autowired
    public StudentExamServiceImpl(ExamMapper examMapper,
                                  ExamPaperMapper examPaperMapper,
                                  ExamPaperQuestionMapper examPaperQuestionMapper,
                                  ExamAnswerMapper examAnswerMapper,
                                  ClassQueryMapper classQueryMapper,
                                  PaperGenerateService paperGenerateService,
                                  PaperSubmitService paperSubmitService,
                                  ProctorService proctorService) {
        this.examMapper = examMapper;
        this.examPaperMapper = examPaperMapper;
        this.examPaperQuestionMapper = examPaperQuestionMapper;
        this.examAnswerMapper = examAnswerMapper;
        this.classQueryMapper = classQueryMapper;
        this.paperGenerateService = paperGenerateService;
        this.paperSubmitService = paperSubmitService;
        this.proctorService = proctorService;
    }

    // ================= 我的考试 =================

    @Override
    public StudentExamListVO listMyExams(Long studentId) {
        if (studentId == null) {
            throw BizException.unauthorized("登录已过期，请重新登录");
        }
        List<Exam> exams = examMapper.selectByStudentWithClass(studentId);
        StudentExamListVO result = new StudentExamListVO();
        if (exams == null || exams.isEmpty()) {
            return result;
        }
        LocalDateTime now = LocalDateTime.now();
        java.util.Map<Long, ExamPaper> ownPapers = new java.util.HashMap<>();
        List<Long> examIds = exams.stream().map(Exam::getId).collect(java.util.stream.Collectors.toList());
        for (ExamPaper paper : examPaperMapper.selectOwnedByExamIds(studentId, examIds)) {
            ownPapers.put(paper.getExamId(), paper);
        }
        for (Exam exam : exams) {
            StudentExamVO vo = toStudentExamVO(exam, ownPapers.get(exam.getId()), now);
            switch (vo.getBucket()) {
                case BUCKET_ONGOING:
                    result.getOngoing().add(vo);
                    break;
                case BUCKET_FINISHED:
                    result.getFinished().add(vo);
                    break;
                default:
                    result.getPending().add(vo);
                    break;
            }
        }
        return result;
    }

    @Override
    public ExamCheckVO getCheckInfo(Long studentId, Long examId) {
        Exam exam = requireExam(examId);
        ExamPaper paper = examPaperMapper.selectByExamAndStudent(examId, studentId);
        if (paper == null) requireClassMember(exam, studentId);

        ExamCheckVO vo = new ExamCheckVO();
        vo.setExamId(exam.getId());
        vo.setTitle(exam.getTitle());
        vo.setDescription(exam.getDescription());
        vo.setClassName(exam.getClassName());
        vo.setStatus(exam.getStatus());
        vo.setStatusLabel(ExamStatus.label(exam.getStatus()));
        vo.setStartTime(DateUtil.format(exam.getStartTime()));
        vo.setEndTime(DateUtil.format(exam.getEndTime()));
        vo.setDurationMinutes(exam.getDurationMinutes());
        vo.setLocationName(exam.getLocationName());
        vo.setRadiusMeters(exam.getRadiusMeters());
        vo.setLocationConfigured(exam.getLatitude() != null && exam.getLongitude() != null);
        vo.setMaxSwitchCount(exam.getMaxSwitchCount());
        vo.setNeedRecord(exam.isRecordRequired());
        vo.setNeedCamera(exam.isCameraRequired());

        if (paper != null) {
            vo.setPaperId(paper.getId());
            vo.setPaperStatus(paper.getStatus());
            vo.setAlreadySubmitted(PaperStatus.isSubmitted(paper.getStatus()));
            vo.setResumed(PaperStatus.IN_PROGRESS.equals(paper.getStatus()));
            vo.setLocationPassed(paper.getLocationPassed());
            vo.setLocationBypass(paper.getLocationBypass());
            vo.setLocationDistance(toDouble(paper.getLocationDistance()));
            vo.setLocationAccuracy(toDouble(paper.getLocationAccuracy()));
            vo.setLocationReady(paper.isLocationBypassed()
                    || (paper.getLocationPassed() != null && paper.getLocationPassed() == 1));
        } else {
            LocationCheckResult cached = readCachedLocation(examId);
            boolean bypassed = vo.isLocationConfigured() && isBypassed(examId, studentId, null);
            vo.setLocationBypass(bypassed ? 1 : 0);
            vo.setLocationReady(bypassed || (cached != null && cached.isPassed()));
            if (cached != null) {
                vo.setLocationDistance(cached.getDistance());
                vo.setLocationAccuracy(cached.getAccuracy());
            }
        }
        return vo;
    }

    // ================= 定位校验 =================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LocationCheckResult checkLocation(Long studentId, Long examId,
                                             double latitude, double longitude, double accuracy) {
        if (studentId == null) {
            throw BizException.unauthorized("登录已过期，请重新登录");
        }
        if (examId == null) {
            throw BizException.badRequest("考试 ID 不能为空");
        }
        if (latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) {
            throw BizException.badRequest("定位坐标不合法");
        }
        if (accuracy <= 0 || Double.isNaN(accuracy)) {
            throw BizException.badRequest("定位精度不合法");
        }

        Exam exam = requireExam(examId);
        requireClassMember(exam, studentId);
        ExamPaper paper = examPaperMapper.selectByExamAndStudent(examId, studentId);

        LocationCheckResult result = new LocationCheckResult();
        result.setRadius(exam.getRadiusMeters() == null ? 30 : exam.getRadiusMeters());
        result.setAccuracy(GeoUtil.round2(accuracy));

        // 考试未开放：不做判定，直接告知
        LocalDateTime now = LocalDateTime.now();
        if (!ExamStatus.canEnter(exam.getStatus())
                || exam.getStartTime() == null || now.isBefore(exam.getStartTime())
                || exam.getEndTime() == null || !now.isBefore(exam.getEndTime())) {
            result.setPassed(false);
            result.setReason(REASON_EXAM_NOT_OPEN);
            result.setDistance(null);
            result.setMessage("不在考试时间范围内，无法进行定位校验");
            return result;
        }

        // 教师已放行（试卷上标记，或试卷尚未生成时的放行留痕）
        if (isBypassed(examId, studentId, paper)) {
            result.setPassed(true);
            result.setReason(REASON_BYPASSED);
            result.setDistance(paper == null ? null : toDouble(paper.getLocationDistance()));
            result.setMessage("教师已手动放行定位校验");
            return result;
        }

        // 教师未配置定位：不做距离判定，直接通过
        if (exam.getLatitude() == null || exam.getLongitude() == null) {
            result.setPassed(true);
            result.setReason(REASON_OK);
            result.setDistance(null);
            result.setMessage("本场考试未设置考试地点，定位校验通过");
            persistLocation(exam, paper, studentId, result, latitude, longitude);
            return result;
        }

        // 服务端 Haversine 判定（前端坐标不可信）
        double distance = GeoUtil.distanceMeters(latitude, longitude,
                exam.getLatitude().doubleValue(), exam.getLongitude().doubleValue());
        result.setDistance(GeoUtil.round2(distance));

        if (accuracy > Constants.LOCATION_ACCURACY_TOLERANCE) {
            // 定位质量差：提示重试，不直接判定作弊（docs/05 3.3 容差设计）
            result.setPassed(false);
            result.setReason(REASON_LOW_ACCURACY);
            result.setMessage("定位精度不足（" + result.getAccuracy() + " 米），请到窗边或室外重试");
        } else if (distance <= result.getRadius()) {
            result.setPassed(true);
            result.setReason(REASON_OK);
            result.setMessage("定位校验通过");
        } else {
            result.setPassed(false);
            result.setReason(REASON_OUT_OF_RANGE);
            result.setMessage("您不在考试地点范围内，请联系教师");
        }

        persistLocation(exam, paper, studentId, result, latitude, longitude);
        return result;
    }

    // ================= 开始考试 =================

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public ExamStartResult startExam(Long studentId, Long examId) {
        if (studentId == null) {
            throw BizException.unauthorized("登录已过期，请重新登录");
        }
        if (examId == null) {
            throw BizException.badRequest("考试 ID 不能为空");
        }

        Exam exam = requireExam(examId);
        LocalDateTime now = LocalDateTime.now();
        // Existing papers can be resumed/settled even after class removal or exam closure.
        ExamPaper existing = examPaperMapper.selectByExamAndStudent(examId, studentId);
        if (existing != null) {
            return resume(exam, existing, studentId, now);
        }

        // Only new papers require a current membership and an active exam.
        if (ExamStatus.PUBLISHED.equals(exam.getStatus()) || ExamStatus.DRAFT.equals(exam.getStatus())) {
            throw BizException.conflict("考试尚未开始");
        }
        if (!ExamStatus.ONGOING.equals(exam.getStatus())) {
            throw BizException.conflict("考试已结束，无法进入");
        }

        // 3. 学生属于该考试所在班级
        requireClassMember(exam, studentId);

        // 4. now ≥ start_time 且 now < end_time
        if (exam.getStartTime() == null || now.isBefore(exam.getStartTime())
                || exam.getEndTime() == null || !now.isBefore(exam.getEndTime())) {
            throw BizException.conflict("不在考试时间范围内");
        }

        // 6. 无其他进行中的考试（B-05）
        List<ExamPaper> others = examPaperMapper.selectInProgressByStudent(studentId);
        if (others != null && others.stream().anyMatch(other -> {
            Exam otherExam = examMapper.selectById(other.getExamId());
            return otherExam == null || PaperDeadline.automaticReason(
                    other.getDeadlineAt(), otherExam.getEndTime(), now) == null;
        })) {
            throw BizException.conflict("您有另一场考试正在进行，请先完成或交卷后再进入");
        }

        // 7. 定位已通过或教师已放行
        boolean locationRequired = exam.getLatitude() != null && exam.getLongitude() != null;
        LocationCheckResult cached = locationRequired ? readCachedLocation(examId) : null;
        boolean bypassed = locationRequired && isBypassed(examId, studentId, null);
        boolean passed = cached != null && cached.isPassed();
        if (locationRequired && !passed && !bypassed) {
            throw BizException.conflict("定位校验未通过，请完成定位校验或联系教师");
        }

        // 生成试卷实例（抽题 + 写快照，单事务，由 M3 实现）
        ExamPaper paper = paperGenerateService.generateForStudent(examId, studentId);
        if (paper == null) {
            throw BizException.conflict("试卷生成失败，请稍后重试");
        }

        // 把进入前的定位结果落到 exam_paper 与 proctor_log
        applyCachedLocation(exam, paper, studentId, cached, bypassed);

        examPaperMapper.updateLastActive(paper.getId());
        proctorService.log(exam.getId(), paper.getId(), studentId,
                ProctorEvent.EXAM_START, "{\"resumed\":false}", null);

        log.info("学生开始考试 paperId={} examId={} studentId={}", paper.getId(), examId, studentId);
        return toStartResult(exam, paper, false, false);
    }

    // ================= 试卷内容 =================

    @Override
    public PaperVO getPaper(Long studentId, Long paperId) {
        ExamPaper paper = requireOwnedPaper(studentId, paperId);
        Exam exam = requireExam(paper.getExamId());

        // 学生端专用查询：严禁返回答案类字段
        List<ExamPaperQuestion> questions = examPaperQuestionMapper.selectForStudent(paperId);

        PaperVO vo = new PaperVO();
        vo.setPaperId(paper.getId());
        vo.setPaperNo(paper.getPaperNo());
        vo.setExamId(paper.getExamId());
        vo.setExamTitle(exam.getTitle());
        vo.setStatus(paper.getStatus());
        vo.setStartedAt(paper.getStartedAt());
        vo.setDeadlineAt(PaperDeadline.effective(paper.getDeadlineAt(), exam.getEndTime()));
        vo.setServerNow(LocalDateTime.now());

        BigDecimal total = BigDecimal.ZERO;
        List<PaperQuestionVO> items = new ArrayList<>(questions == null ? 0 : questions.size());
        if (questions != null) {
            for (ExamPaperQuestion q : questions) {
                PaperQuestionVO item = new PaperQuestionVO();
                item.setPaperQuestionId(q.getId());
                item.setSortOrder(q.getSortOrder());
                item.setTypeName(q.getTypeName());
                item.setAnswerForm(q.getAnswerForm());
                item.setStem(q.getStemSnapshot());
                item.setScore(q.getScore());
                item.setOptions(parseOptions(q.getOptionsSnapshot()));
                item.setAnswerChoice(q.getAnswerChoice());
                item.setAnswerText(q.getAnswerText());
                item.setSavedAnswer(AnswerForm.TEXT.equals(q.getAnswerForm())
                        ? q.getAnswerText() : q.getAnswerChoice());
                items.add(item);
                if (q.getScore() != null) {
                    total = total.add(q.getScore());
                }
            }
        }
        vo.setQuestions(items);
        vo.setTotalScore(total.setScale(1, RoundingMode.HALF_UP));
        return vo;
    }

    // ================= 自动保存 =================

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public SaveAnswerResult saveAnswer(Long studentId, Long paperId, SaveAnswerRequest request) {
        ExamPaper paper = requireOwnedPaper(studentId, paperId, true);
        if (!PaperStatus.IN_PROGRESS.equals(paper.getStatus())) {
            throw BizException.conflict("试卷已交卷，无法继续作答");
        }
        Exam exam = requireExam(paper.getExamId());
        if (PaperDeadline.automaticReason(paper.getDeadlineAt(), exam.getEndTime(), LocalDateTime.now()) != null) {
            throw BizException.conflict("作答已截止，无法继续保存");
        }
        if (request == null || request.getPaperQuestionId() == null) {
            throw BizException.badRequest("缺少参数 paperQuestionId");
        }

        // 题目必须属于本试卷
        ExamPaperQuestion question = examPaperQuestionMapper.selectById(request.getPaperQuestionId());
        if (question == null || !paperId.equals(question.getPaperId())) {
            throw BizException.badRequest("题目不属于该试卷");
        }

        ExamAnswer answer = new ExamAnswer();
        answer.setPaperId(paperId);
        answer.setPaperQuestionId(question.getId());
        if (AnswerForm.TEXT.equals(question.getAnswerForm())) {
            answer.setAnswerText(truncate(request.getAnswerText(), MAX_ANSWER_TEXT));
            answer.setAnswerChoice(null);
        } else {
            String choice = truncate(request.getAnswerChoice(), MAX_ANSWER_CHOICE);
            answer.setAnswerChoice(AnswerForm.normalizeAnswer(question.getAnswerForm(), choice));
            answer.setAnswerText(null);
        }
        examAnswerMapper.upsert(answer);
        examPaperMapper.updateLastActive(paperId);

        SaveAnswerResult result = new SaveAnswerResult();
        result.setSavedAt(LocalDateTime.now());
        result.setAnsweredCount(examPaperMapper.countAnswered(paperId));
        return result;
    }

    // ================= 交卷 =================

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public SubmitResult submitPaper(Long studentId, Long paperId) {
        ExamPaper paper = requireOwnedPaper(studentId, paperId, true);
        boolean alreadySubmitted = PaperStatus.isSubmitted(paper.getStatus());
        ExamPaper submitted = paper;
        if (!alreadySubmitted) {
            Exam exam = requireExam(paper.getExamId());
            String reason = PaperDeadline.automaticReason(paper.getDeadlineAt(), exam.getEndTime(), LocalDateTime.now());
            submitted = paperSubmitService.submit(paperId, reason == null ? PaperStatus.SUBMIT_MANUAL : reason);
        }
        if (submitted == null) {
            throw BizException.notFound("试卷不存在");
        }

        SubmitResult result = new SubmitResult();
        result.setPaperId(submitted.getId());
        result.setPaperNo(submitted.getPaperNo());
        result.setStatus(submitted.getStatus());
        result.setStatusLabel(PaperStatus.label(submitted.getStatus()));
        result.setSubmitType(submitted.getSubmitType());
        result.setSubmitTypeLabel(PaperStatus.submitTypeLabel(submitted.getSubmitType()));
        result.setSubmittedAt(submitted.getSubmittedAt());
        result.setNewlySubmitted(!alreadySubmitted);
        result.setFinished(true);
        return result;
    }

    // ================= 结果页 =================

    @Override
    public ExamResultVO getResult(Long studentId, Long paperId) {
        ExamPaper paper = requireOwnedPaper(studentId, paperId);
        Exam exam = requireExam(paper.getExamId());

        ExamResultVO vo = new ExamResultVO();
        vo.setPaperId(paper.getId());
        vo.setPaperNo(paper.getPaperNo());
        vo.setExamId(exam.getId());
        vo.setExamTitle(exam.getTitle());
        vo.setClassName(exam.getClassName());
        vo.setStatus(paper.getStatus());
        vo.setStatusLabel(PaperStatus.label(paper.getStatus()));
        vo.setSubmitType(paper.getSubmitType());
        vo.setSubmitTypeLabel(PaperStatus.submitTypeLabel(paper.getSubmitType()));
        vo.setStartedAt(paper.getStartedAt());
        vo.setDeadlineAt(PaperDeadline.effective(paper.getDeadlineAt(), exam.getEndTime()));
        vo.setSubmittedAt(paper.getSubmittedAt());
        vo.setSwitchCount(paper.getSwitchCount());
        vo.setSwitchLimit(exam.getMaxSwitchCount());
        vo.setFullscreenExitCount(paper.getFullscreenExitCount());
        vo.setMultiTabCount(paper.getMultiTabCount());
        vo.setAnsweredCount(examPaperMapper.countAnswered(paperId));
        vo.setTotalCount(examPaperQuestionMapper.countByPaperId(paperId));
        vo.setLocationPassed(paper.getLocationPassed());
        vo.setLocationBypass(paper.getLocationBypass());
        vo.setLocationDistance(toDouble(paper.getLocationDistance()));
        vo.setLocationAccuracy(toDouble(paper.getLocationAccuracy()));
        vo.setGradePublished(exam.gradePublishedFlag());
        return vo;
    }

    // ================= 归属校验 =================

    @Override
    public ExamPaper requireOwnedPaper(Long studentId, Long paperId) {
        return requireOwnedPaper(studentId, paperId, false);
    }

    private ExamPaper requireOwnedPaper(Long studentId, Long paperId, boolean forUpdate) {
        if (studentId == null) {
            throw BizException.unauthorized("登录已过期，请重新登录");
        }
        if (paperId == null) {
            throw BizException.badRequest("缺少参数 paperId");
        }
        ExamPaper paper = forUpdate ? examPaperMapper.selectByIdForUpdate(paperId)
                : examPaperMapper.selectById(paperId);
        if (paper == null) {
            throw BizException.notFound("试卷不存在");
        }
        if (!studentId.equals(paper.getStudentId())) {
            throw BizException.forbidden("无权访问该试卷");
        }
        return paper;
    }

    // ================= 内部方法 =================

    /** 断点续答：已有实例不重新抽题（B-06 / B-07） */
    private ExamStartResult resume(Exam exam, ExamPaper paper, Long studentId, LocalDateTime now) {
        if (PaperStatus.isSubmitted(paper.getStatus())) {
            // 已交卷 → 跳结果页
            return toStartResult(exam, paper, true, true);
        }
        if (!PaperStatus.IN_PROGRESS.equals(paper.getStatus())) {
            throw BizException.conflict("试卷状态异常，请联系教师");
        }
        // 到个人上限或教师提前结束：先统一交卷，再跳结果页。
        String reason = PaperDeadline.automaticReason(paper.getDeadlineAt(), exam.getEndTime(), now);
        if (reason != null) {
            ExamPaper submitted = paperSubmitService.submit(paper.getId(), reason);
            log.info("续答时发现已超时，执行强制交卷 paperId={} studentId={}", paper.getId(), studentId);
            return toStartResult(exam, submitted == null ? paper : submitted, true, true);
        }
        examPaperMapper.updateLastActive(paper.getId());
        proctorService.log(exam.getId(), paper.getId(), studentId,
                ProctorEvent.RECONNECT, "{\"resumed\":true}", null);
        return toStartResult(exam, paper, true, false);
    }

    private ExamStartResult toStartResult(Exam exam, ExamPaper paper, boolean resumed, boolean finished) {
        ExamStartResult result = new ExamStartResult();
        result.setPaperId(paper.getId());
        result.setPaperNo(paper.getPaperNo());
        result.setDeadlineAt(PaperDeadline.effective(paper.getDeadlineAt(), exam.getEndTime()));
        result.setServerNow(LocalDateTime.now());
        result.setResumed(resumed);
        result.setNeedRecord(exam.isRecordRequired());
        result.setNeedCamera(exam.isCameraRequired());
        result.setMaxSwitchCount(exam.getMaxSwitchCount());
        result.setQuestionCount(examPaperQuestionMapper.countByPaperId(paper.getId()));
        result.setStatus(paper.getStatus());
        result.setFinished(finished);
        return result;
    }

    private Exam requireExam(Long examId) {
        if (examId == null) {
            throw BizException.badRequest("考试 ID 不能为空");
        }
        Exam exam = examMapper.selectById(examId);
        if (exam == null) {
            throw BizException.notFound("考试不存在");
        }
        return exam;
    }

    private void requireClassMember(Exam exam, Long studentId) {
        if (exam.getClassId() == null || classQueryMapper.isMember(exam.getClassId(), studentId) <= 0) {
            throw BizException.forbidden("您不在该考试所在的班级中");
        }
    }

    /** 教师是否已放行定位 */
    private boolean isBypassed(Long examId, Long studentId, ExamPaper paper) {
        if (paper != null && paper.isLocationBypassed()) {
            return true;
        }
        return proctorService.hasBypassMarker(examId, studentId);
    }

    /** 定位结果留痕：试卷已存在则直接落库，否则暂存 Session 待生成实例后落库 */
    private void persistLocation(Exam exam, ExamPaper paper, Long studentId,
                                 LocationCheckResult result, double latitude, double longitude) {
        if (paper == null) {
            cacheLocation(exam.getId(), result);
            return;
        }
        writeLocation(exam, paper, studentId, result, latitude, longitude);
    }

    private void writeLocation(Exam exam, ExamPaper paper, Long studentId,
                               LocationCheckResult result, double latitude, double longitude) {
        examPaperMapper.updateLocation(paper.getId(), result.isPassed() ? 1 : 0,
                BigDecimal.valueOf(latitude).setScale(7, RoundingMode.HALF_UP),
                BigDecimal.valueOf(longitude).setScale(7, RoundingMode.HALF_UP),
                result.getAccuracy() == null ? null : BigDecimal.valueOf(result.getAccuracy()),
                result.getDistance() == null ? null : BigDecimal.valueOf(result.getDistance()));

        String detail = "{\"distance\":" + (result.getDistance() == null ? "null" : result.getDistance())
                + ",\"radius\":" + result.getRadius()
                + ",\"accuracy\":" + (result.getAccuracy() == null ? "null" : result.getAccuracy())
                + ",\"reason\":\"" + result.getReason() + "\"}";
        proctorService.log(exam.getId(), paper.getId(), studentId,
                locationEventType(result), detail, null);
    }

    private String locationEventType(LocationCheckResult result) {
        if (result.isPassed()) {
            return ProctorEvent.LOCATION_PASS;
        }
        if (REASON_LOW_ACCURACY.equals(result.getReason())) {
            return EVENT_LOCATION_LOW_ACCURACY;
        }
        return ProctorEvent.LOCATION_OUT;
    }

    /** 把进入前的定位结果落到新生成的试卷实例上 */
    private void applyCachedLocation(Exam exam, ExamPaper paper, Long studentId,
                                     LocationCheckResult cached, boolean bypassed) {
        if (bypassed) {
            examPaperMapper.updateLocationBypass(paper.getId(), 1);
            proctorService.log(exam.getId(), paper.getId(), studentId,
                    ProctorEvent.LOCATION_BYPASS, "{\"source\":\"beforeStart\"}", null);
            clearCachedLocation(exam.getId());
            return;
        }
        if (cached == null) {
            return;
        }
        examPaperMapper.updateLocation(paper.getId(), cached.isPassed() ? 1 : 0,
                null, null,
                cached.getAccuracy() == null ? null : BigDecimal.valueOf(cached.getAccuracy()),
                cached.getDistance() == null ? null : BigDecimal.valueOf(cached.getDistance()));
        proctorService.log(exam.getId(), paper.getId(), studentId,
                locationEventType(cached), "{\"reason\":\"" + cached.getReason() + "\"}", null);
        clearCachedLocation(exam.getId());
    }

    // ---- Session 暂存 ----

    private void cacheLocation(Long examId, LocationCheckResult result) {
        HttpSession session = WebUtil.currentSession(true);
        if (session != null) {
            session.setAttribute(SESSION_LOCATION_PREFIX + examId, result);
        }
    }

    private LocationCheckResult readCachedLocation(Long examId) {
        HttpSession session = WebUtil.currentSession(false);
        if (session == null) {
            return null;
        }
        Object obj = session.getAttribute(SESSION_LOCATION_PREFIX + examId);
        return obj instanceof LocationCheckResult ? (LocationCheckResult) obj : null;
    }

    private void clearCachedLocation(Long examId) {
        HttpSession session = WebUtil.currentSession(false);
        if (session != null) {
            session.removeAttribute(SESSION_LOCATION_PREFIX + examId);
        }
    }

    // ---- 转换 ----

    private StudentExamVO toStudentExamVO(Exam exam, ExamPaper paper, LocalDateTime now) {
        StudentExamVO vo = new StudentExamVO();
        vo.setExamId(exam.getId());
        vo.setTitle(exam.getTitle());
        vo.setDescription(exam.getDescription());
        vo.setClassName(exam.getClassName());
        vo.setRuleName(exam.getRuleName());
        vo.setStartTime(exam.getStartTime());
        vo.setEndTime(exam.getEndTime());
        vo.setDurationMinutes(exam.getDurationMinutes());
        vo.setLocationName(exam.getLocationName());
        vo.setStatus(exam.getStatus());
        vo.setStatusLabel(ExamStatus.label(exam.getStatus()));
        vo.setMaxSwitchCount(exam.getMaxSwitchCount());
        vo.setNeedRecord(exam.getNeedRecord());
        vo.setNeedCamera(exam.getNeedCamera());
        vo.setRadiusMeters(exam.getRadiusMeters());
        vo.setTotalScore(exam.getTotalScore());
        vo.setLocationConfigured(exam.getLatitude() != null && exam.getLongitude() != null);
        vo.setGradePublished(exam.gradePublishedFlag());

        boolean submitted = paper != null && PaperStatus.isSubmitted(paper.getStatus());
        boolean inProgress = paper != null && PaperStatus.IN_PROGRESS.equals(paper.getStatus());

        if (paper != null) {
            vo.setPaperId(paper.getId());
            vo.setPaperNo(paper.getPaperNo());
            vo.setPaperStatus(paper.getStatus());
            vo.setPaperStatusLabel(PaperStatus.label(paper.getStatus()));
            vo.setStartedAt(paper.getStartedAt());
            vo.setDeadlineAt(PaperDeadline.effective(paper.getDeadlineAt(), exam.getEndTime()));
            vo.setSubmittedAt(paper.getSubmittedAt());
            vo.setSubmitType(paper.getSubmitType());
            vo.setSubmitTypeLabel(PaperStatus.submitTypeLabel(paper.getSubmitType()));
            vo.setSwitchCount(paper.getSwitchCount());
            vo.setLocationPassed(paper.getLocationPassed());
            vo.setLocationBypass(paper.getLocationBypass());
            vo.setLocationDistance(paper.getLocationDistance() == null
                    ? null : paper.getLocationDistance().intValue());
        }

        boolean examOver = exam.getEndTime() != null && !now.isBefore(exam.getEndTime());
        boolean inWindow = exam.getStartTime() != null && !now.isBefore(exam.getStartTime())
                && exam.getEndTime() != null && now.isBefore(exam.getEndTime());

        if (submitted || (!inProgress && (examOver || ExamStatus.ENDED.equals(exam.getStatus())
                || ExamStatus.GRADING.equals(exam.getStatus()) || ExamStatus.GRADED.equals(exam.getStatus())))) {
            vo.setBucket(BUCKET_FINISHED);
        } else if (inProgress) {
            vo.setBucket(BUCKET_ONGOING);
        } else {
            vo.setBucket(BUCKET_PENDING);
        }

        vo.setSubmitted(submitted);
        vo.setResumed(inProgress);
        vo.setCanEnter(ExamStatus.ONGOING.equals(exam.getStatus()) && inWindow && !submitted);
        return vo;
    }

    private List<OptionSnapshotDto> parseOptions(String optionsSnapshot) {
        if (optionsSnapshot == null || optionsSnapshot.isBlank()) {
            return new ArrayList<>();
        }
        try {
            return JacksonObjectMapperFactory.shared().readValue(optionsSnapshot,
                    new TypeReference<List<OptionSnapshotDto>>() {
                    });
        } catch (Exception e) {
            log.warn("解析选项快照失败，已忽略该题选项", e);
            return new ArrayList<>();
        }
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed.length() > max ? trimmed.substring(0, max) : trimmed;
    }

    private static Double toDouble(BigDecimal value) {
        return value == null ? null : value.doubleValue();
    }
}

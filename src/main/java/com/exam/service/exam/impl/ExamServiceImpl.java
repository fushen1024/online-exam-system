package com.exam.service.exam.impl;

import com.exam.common.BizException;
import com.exam.common.ExamStatus;
import com.exam.common.MsgType;
import com.exam.dto.exam.ExamPublishResult;
import com.exam.dto.exam.ExamSaveRequest;
import com.exam.dto.exam.ExamVO;
import com.exam.dto.exam.PaperPreviewVO;
import com.exam.entity.ClassInfo;
import com.exam.entity.Exam;
import com.exam.entity.ExamPaperQuestion;
import com.exam.entity.PaperRule;
import com.exam.mapper.ClassQueryMapper;
import com.exam.mapper.ExamMapper;
import com.exam.mapper.ExamPaperMapper;
import com.exam.service.exam.ExamService;
import com.exam.service.message.MessageService;
import com.exam.service.paper.PaperGenerateService;
import com.exam.service.rule.PaperRuleService;
import com.exam.util.DateUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 考试服务实现。
 */
@Service
public class ExamServiceImpl implements ExamService {

    private static final Logger log = LoggerFactory.getLogger(ExamServiceImpl.class);

    /** 默认定位半径（米） */
    private static final int DEFAULT_RADIUS = 30;
    /** 默认切屏次数上限 */
    private static final int DEFAULT_MAX_SWITCH = 3;
    /** 标题最大长度 */
    private static final int MAX_TITLE = 150;
    /** 说明最大长度 */
    private static final int MAX_DESCRIPTION = 500;
    /** 地点名称最大长度 */
    private static final int MAX_LOCATION = 150;

    private final ExamMapper examMapper;
    private final ExamPaperMapper examPaperMapper;
    private final ClassQueryMapper classQueryMapper;
    private final PaperRuleService paperRuleService;
    private final PaperGenerateService paperGenerateService;
    private final MessageService messageService;

    @Autowired
    public ExamServiceImpl(ExamMapper examMapper,
                           ExamPaperMapper examPaperMapper,
                           ClassQueryMapper classQueryMapper,
                           PaperRuleService paperRuleService,
                           PaperGenerateService paperGenerateService,
                           MessageService messageService) {
        this.examMapper = examMapper;
        this.examPaperMapper = examPaperMapper;
        this.classQueryMapper = classQueryMapper;
        this.paperRuleService = paperRuleService;
        this.paperGenerateService = paperGenerateService;
        this.messageService = messageService;
    }

    // ================= 查询 =================

    @Override
    public List<ExamVO> listExams(Long teacherId, String status) {
        String filter = (status == null || status.isBlank()) ? null : status.trim().toUpperCase();
        List<Exam> exams = examMapper.selectByTeacher(teacherId, filter);
        List<ExamVO> vos = new ArrayList<>(exams == null ? 0 : exams.size());
        if (exams != null) {
            for (Exam exam : exams) {
                vos.add(toVO(exam));
            }
        }
        return vos;
    }

    @Override
    public ExamVO getDetail(Long teacherId, Long examId) {
        Exam exam = requireOwnedExam(teacherId, examId);
        ExamVO vo = toVO(exam);
        // 详情查询未带统计列，此处用共享只读 Mapper 补齐
        vo.setSubmittedCount(examPaperMapper.countSubmittedByExam(exam.getId()));
        vo.setStudentCount(classQueryMapper.countMembers(exam.getClassId()));
        return vo;
    }

    @Override
    public Exam requireOwnedExam(Long teacherId, Long examId) {
        if (examId == null) {
            throw BizException.badRequest("考试 ID 不能为空");
        }
        Exam exam = examMapper.selectByIdAndTeacher(examId, teacherId);
        if (exam == null) {
            throw BizException.notFound("考试不存在或无权访问");
        }
        return exam;
    }

    // ================= 保存草稿 =================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ExamVO saveExam(Long teacherId, ExamSaveRequest request) {
        if (request == null) {
            throw BizException.badRequest("请填写考试信息");
        }

        String title = request.getTitle() == null ? null : request.getTitle().trim();
        if (title == null || title.isEmpty()) {
            throw BizException.badRequest("请填写考试标题");
        }
        if (title.length() > MAX_TITLE) {
            throw BizException.badRequest("考试标题不能超过 " + MAX_TITLE + " 位");
        }
        if (request.getDescription() != null && request.getDescription().trim().length() > MAX_DESCRIPTION) {
            throw BizException.badRequest("考试说明不能超过 " + MAX_DESCRIPTION + " 位");
        }
        if (request.getLocationName() != null && request.getLocationName().trim().length() > MAX_LOCATION) {
            throw BizException.badRequest("地点名称不能超过 " + MAX_LOCATION + " 位");
        }

        if (request.getClassId() == null) {
            throw BizException.badRequest("请选择班级");
        }
        if (request.getRuleId() == null) {
            throw BizException.badRequest("请选择组卷规则");
        }
        // 班级与规则必须属于本人
        ClassInfo classInfo = classQueryMapper.selectByIdAndTeacher(request.getClassId(), teacherId);
        if (classInfo == null) {
            throw BizException.notFound("班级不存在或无权访问");
        }
        PaperRule rule = paperRuleService.requireOwnedRule(teacherId, request.getRuleId());

        LocalDateTime startTime = DateUtil.parse(request.getStartTime());
        LocalDateTime endTime = DateUtil.parse(request.getEndTime());
        if (startTime == null) {
            throw BizException.badRequest("请填写开始时间（格式 yyyy-MM-dd HH:mm）");
        }
        if (endTime == null) {
            throw BizException.badRequest("请填写结束时间（格式 yyyy-MM-dd HH:mm）");
        }
        if (!endTime.isAfter(startTime)) {
            throw BizException.badRequest("结束时间必须晚于开始时间");
        }

        Integer duration = request.getDurationMinutes();
        if (duration == null || duration <= 0) {
            throw BizException.badRequest("作答时长必须大于 0 分钟");
        }

        Integer radius = request.getRadiusMeters() == null ? DEFAULT_RADIUS : request.getRadiusMeters();
        if (radius <= 0) {
            throw BizException.badRequest("定位半径必须大于 0 米");
        }
        Integer maxSwitch = request.getMaxSwitchCount() == null
                ? DEFAULT_MAX_SWITCH : request.getMaxSwitchCount();
        if (maxSwitch < 0) {
            throw BizException.badRequest("切屏次数上限不能为负数");
        }

        Exam exam = new Exam();
        exam.setTeacherId(teacherId);
        exam.setClassId(classInfo.getId());
        exam.setRuleId(rule.getId());
        exam.setTitle(title);
        exam.setDescription(trimToNull(request.getDescription()));
        exam.setStartTime(startTime);
        exam.setEndTime(endTime);
        exam.setDurationMinutes(duration);
        exam.setLocationName(trimToNull(request.getLocationName()));
        exam.setLatitude(request.getLatitude());
        exam.setLongitude(request.getLongitude());
        exam.setRadiusMeters(radius);
        exam.setMaxSwitchCount(maxSwitch);
        exam.setNeedRecord(request.getNeedRecord() == null ? 1 : (request.getNeedRecord() == 1 ? 1 : 0));
        exam.setNeedCamera(request.getNeedCamera() == null ? 1 : (request.getNeedCamera() == 1 ? 1 : 0));

        if (request.getId() == null) {
            exam.setStatus(ExamStatus.DRAFT);
            examMapper.insert(exam);
            log.info("教师发起考试 examId={} teacherId={} classId={} ruleId={}",
                    exam.getId(), teacherId, classInfo.getId(), rule.getId());
        } else {
            Exam exists = requireOwnedExam(teacherId, request.getId());
            // 仅 DRAFT 可编辑（docs/04 3.3）
            if (!ExamStatus.DRAFT.equals(exists.getStatus())) {
                throw BizException.conflict("仅草稿状态的考试可编辑，当前状态："
                        + ExamStatus.label(exists.getStatus()));
            }
            exam.setId(exists.getId());
            int rows = examMapper.update(exam);
            if (rows == 0) {
                throw BizException.notFound("考试不存在或无权操作");
            }
            log.info("教师编辑考试 examId={} teacherId={}", exists.getId(), teacherId);
        }
        return getDetail(teacherId, exam.getId());
    }

    // ================= 状态操作 =================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ExamPublishResult publishExam(Long teacherId, Long examId) {
        Exam exam = requireOwnedExam(teacherId, examId);
        if (!ExamStatus.DRAFT.equals(exam.getStatus())) {
            throw BizException.conflict("仅草稿状态的考试可发布，当前状态："
                    + ExamStatus.label(exam.getStatus()));
        }

        int rows = examMapper.updateStatusConditional(exam.getId(), ExamStatus.DRAFT, ExamStatus.PUBLISHED);
        if (rows == 0) {
            throw BizException.conflict("考试状态已变更，请刷新后重试");
        }

        // 事务内推送考试通知（F-65）
        String title = "考试通知：" + exam.getTitle();
        StringBuilder content = new StringBuilder();
        content.append("考试「").append(exam.getTitle()).append("」已发布。")
                .append("开始时间：").append(DateUtil.formatMin(exam.getStartTime()))
                .append("，结束时间：").append(DateUtil.formatMin(exam.getEndTime()))
                .append("，作答时长：").append(exam.getDurationMinutes()).append(" 分钟。");
        if (exam.getLocationName() != null) {
            content.append("地点：").append(exam.getLocationName()).append("。");
        }
        content.append("请按时进入考试。");
        messageService.sendToClass(teacherId, exam.getClassId(), MsgType.EXAM, title,
                content.toString(), exam.getId());

        int studentCount = classQueryMapper.countMembers(exam.getClassId());

        ExamPublishResult result = new ExamPublishResult();
        result.setExamId(exam.getId());
        result.setStatus(ExamStatus.PUBLISHED);
        result.setStudentCount(studentCount);
        result.setNotified(true);
        // B-03：班级无学生时允许发布，但提示
        result.setMessage(studentCount == 0
                ? "考试已发布，但当前班级暂无学生"
                : "考试已发布，已通知班级 " + studentCount + " 名学生");

        log.info("教师发布考试 examId={} teacherId={} classId={} 学生数={}",
                exam.getId(), teacherId, exam.getClassId(), studentCount);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void withdrawExam(Long teacherId, Long examId) {
        Exam exam = requireOwnedExam(teacherId, examId);
        if (!ExamStatus.PUBLISHED.equals(exam.getStatus())) {
            throw BizException.conflict("仅已发布状态的考试可撤回，当前状态："
                    + ExamStatus.label(exam.getStatus()));
        }
        // 仅未开始时可撤回：UPDATE 带 status 与 start_time 条件
        int rows = examMapper.withdraw(exam.getId(), LocalDateTime.now());
        if (rows == 0) {
            throw BizException.conflict("考试已开始，无法撤回");
        }
        log.info("教师撤回考试 examId={} teacherId={}", exam.getId(), teacherId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void endExam(Long teacherId, Long examId) {
        Exam exam = requireOwnedExam(teacherId, examId);
        if (!ExamStatus.ONGOING.equals(exam.getStatus())) {
            throw BizException.conflict("仅进行中的考试可提前结束，当前状态："
                    + ExamStatus.label(exam.getStatus()));
        }
        int rows = examMapper.endEarly(exam.getId());
        if (rows == 0) {
            throw BizException.conflict("考试状态已变更，请刷新后重试");
        }
        log.info("教师提前结束考试 examId={} teacherId={}", exam.getId(), teacherId);
    }

    // ================= 样卷预览 =================

    @Override
    public PaperPreviewVO previewPaper(Long teacherId, Long examId, Long ruleId) {
        Long targetRuleId = ruleId;
        if (examId != null) {
            Exam exam = requireOwnedExam(teacherId, examId);
            targetRuleId = exam.getRuleId();
        }
        if (targetRuleId == null) {
            throw BizException.badRequest("请指定考试或组卷规则");
        }
        PaperRule rule = paperRuleService.requireOwnedRule(teacherId, targetRuleId);

        List<ExamPaperQuestion> questions = paperGenerateService.previewByRule(rule.getId(), teacherId);

        PaperPreviewVO vo = new PaperPreviewVO();
        vo.setRuleId(rule.getId());
        vo.setRuleName(rule.getName());
        vo.setQuestions(questions);
        vo.setQuestionCount(questions.size());
        vo.setTotalScore(sumScore(questions));
        return vo;
    }

    // ================= 内部方法 =================

    private ExamVO toVO(Exam exam) {
        ExamVO vo = new ExamVO();
        vo.setId(exam.getId());
        vo.setClassId(exam.getClassId());
        vo.setClassName(exam.getClassName());
        vo.setRuleId(exam.getRuleId());
        vo.setRuleName(exam.getRuleName());
        vo.setTitle(exam.getTitle());
        vo.setDescription(exam.getDescription());
        vo.setStartTime(exam.getStartTime());
        vo.setEndTime(exam.getEndTime());
        vo.setDurationMinutes(exam.getDurationMinutes());
        vo.setLocationName(exam.getLocationName());
        vo.setLatitude(exam.getLatitude());
        vo.setLongitude(exam.getLongitude());
        vo.setRadiusMeters(exam.getRadiusMeters());
        vo.setMaxSwitchCount(exam.getMaxSwitchCount());
        vo.setNeedRecord(exam.getNeedRecord());
        vo.setNeedCamera(exam.getNeedCamera());
        vo.setStatus(exam.getStatus());
        vo.setStatusLabel(ExamStatus.label(exam.getStatus()));
        vo.setGradePublished(exam.getGradePublished());
        vo.setGradePublishedAt(exam.getGradePublishedAt());
        vo.setCreatedAt(exam.getCreatedAt());
        vo.setUpdatedAt(exam.getUpdatedAt());
        vo.setTotalScore(exam.getTotalScore());
        vo.setSubmittedCount(exam.getSubmittedCount());
        vo.setStudentCount(exam.getStudentCount());

        // 状态与操作的对应关系（docs/04 3.3）
        boolean draft = ExamStatus.DRAFT.equals(exam.getStatus());
        boolean published = ExamStatus.PUBLISHED.equals(exam.getStatus());
        boolean ongoing = ExamStatus.ONGOING.equals(exam.getStatus());
        vo.setEditable(draft);
        vo.setPublishable(draft);
        vo.setWithdrawable(published && exam.getStartTime() != null
                && LocalDateTime.now().isBefore(exam.getStartTime()));
        vo.setEndable(ongoing);
        vo.setGradable(ExamStatus.canGrade(exam.getStatus()));
        return vo;
    }

    private BigDecimal sumScore(List<ExamPaperQuestion> questions) {
        BigDecimal sum = BigDecimal.ZERO;
        for (ExamPaperQuestion q : questions) {
            if (q.getScore() != null) {
                sum = sum.add(q.getScore());
            }
        }
        return sum;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim();
        return v.isEmpty() ? null : v;
    }
}

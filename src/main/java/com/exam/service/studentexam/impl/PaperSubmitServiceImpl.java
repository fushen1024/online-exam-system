package com.exam.service.studentexam.impl;

import com.exam.common.BizException;
import com.exam.common.PaperStatus;
import com.exam.common.ProctorEvent;
import com.exam.entity.ExamPaper;
import com.exam.entity.ProctorLog;
import com.exam.mapper.ExamPaperMapper;
import com.exam.mapper.ProctorLogMapper;
import com.exam.service.grade.PaperGradeService;
import com.exam.service.paper.PaperSubmitService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * 统一交卷服务实现（docs/04 4.3、docs/05 5.3）。
 * <p>
 * 主动交卷 / 超时 / 切屏超限 / 教师强制四条路径<b>共用本方法</b>，靠
 * {@code UPDATE ... WHERE id=? AND status='IN_PROGRESS'} 的影响行数裁决：
 * <ul>
 *   <li>影响行数 = 1 → 本次生效，执行客观题判分并写成绩（同一事务）</li>
 *   <li>影响行数 = 0 → 已被其他路径提交，直接返回已有结果（幂等）</li>
 * </ul>
 * <p>
 * 判分由 M5 的 {@link PaperGradeService#gradeOnSubmit(Long)} 完成；为避免 M5 实现缺失时
 * 影响容器启动，此处用 {@link ObjectProvider} 延迟获取，缺失时仅记告警不阻塞交卷。
 */
@Service
public class PaperSubmitServiceImpl implements PaperSubmitService {

    private static final Logger log = LoggerFactory.getLogger(PaperSubmitServiceImpl.class);

    private final ExamPaperMapper examPaperMapper;
    private final ProctorLogMapper proctorLogMapper;
    private final ObjectProvider<PaperGradeService> paperGradeServiceProvider;

    @Autowired
    public PaperSubmitServiceImpl(ExamPaperMapper examPaperMapper,
                                  ProctorLogMapper proctorLogMapper,
                                  ObjectProvider<PaperGradeService> paperGradeServiceProvider) {
        this.examPaperMapper = examPaperMapper;
        this.proctorLogMapper = proctorLogMapper;
        this.paperGradeServiceProvider = paperGradeServiceProvider;
    }

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public ExamPaper submit(Long paperId, String submitType) {
        if (paperId == null) {
            throw BizException.badRequest("试卷 ID 不能为空");
        }
        String type = normalizeSubmitType(submitType);

        ExamPaper paper = examPaperMapper.selectByIdForUpdate(paperId);
        if (paper == null) {
            throw BizException.notFound("试卷不存在");
        }

        // 主动交卷 → SUBMITTED；其余三种（超时 / 切屏超限 / 教师强制）→ FORCE_SUBMITTED
        String newStatus = PaperStatus.SUBMIT_MANUAL.equals(type)
                ? PaperStatus.SUBMITTED
                : PaperStatus.FORCE_SUBMITTED;

        int affected = examPaperMapper.updateSubmitConditional(paperId, newStatus, type);
        if (affected != 1) {
            // 已被其他路径提交：直接返回已有结果，不重复判分（幂等）
            ExamPaper existing = examPaperMapper.selectById(paperId);
            log.info("交卷幂等：试卷已被其他路径提交 paperId={} status={} submitType={}",
                    paperId, existing == null ? null : existing.getStatus(),
                    existing == null ? null : existing.getSubmitType());
            return existing;
        }

        // 判分与写成绩在同一事务中完成
        PaperGradeService gradeService = paperGradeServiceProvider.getIfAvailable();
        if (gradeService != null) {
            BigDecimal objectiveScore = gradeService.gradeOnSubmit(paperId);
            log.info("交卷判分完成 paperId={} submitType={} 客观题得分={}", paperId, type, objectiveScore);
        } else {
            log.warn("判分服务尚未就绪，本次交卷跳过客观题判分 paperId={} submitType={}", paperId, type);
        }

        // 交卷后写监考日志
        writeSubmitLog(paper, type);

        return examPaperMapper.selectById(paperId);
    }

    /** 交卷类型白名单校验 */
    private String normalizeSubmitType(String submitType) {
        if (submitType == null || submitType.isBlank()) {
            throw BizException.badRequest("交卷类型不能为空");
        }
        String type = submitType.trim().toUpperCase();
        switch (type) {
            case PaperStatus.SUBMIT_MANUAL:
            case PaperStatus.SUBMIT_TIMEOUT:
            case PaperStatus.SUBMIT_SWITCH_LIMIT:
            case PaperStatus.SUBMIT_TEACHER_FORCE:
                return type;
            default:
                throw BizException.badRequest("非法的交卷类型：" + submitType);
        }
    }

    /** 交卷留痕：主动交卷记 SUBMIT，其余记 FORCE_SUBMIT */
    private void writeSubmitLog(ExamPaper paper, String type) {
        ProctorLog logEntry = new ProctorLog();
        logEntry.setExamId(paper.getExamId());
        logEntry.setPaperId(paper.getId());
        logEntry.setStudentId(paper.getStudentId());
        logEntry.setEventType(PaperStatus.SUBMIT_MANUAL.equals(type)
                ? ProctorEvent.SUBMIT : ProctorEvent.FORCE_SUBMIT);
        logEntry.setDetail("{\"submitType\":\"" + type + "\"}");
        proctorLogMapper.insert(logEntry);
    }
}

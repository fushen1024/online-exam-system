package com.exam.task;

import com.exam.common.PaperDeadline;
import com.exam.entity.ExamPaper;
import com.exam.mapper.ExamPaperMapper;
import com.exam.service.paper.PaperSubmitService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 超时强制交卷任务（docs/04 第 8 章、docs/01 F-98）。
 * <p>
 * 每 1 分钟扫描已到个人截止时间或考试结束时间的进行中试卷，
 * 逐条调用与主动交卷<b>同一个</b> {@link PaperSubmitService#submit} 方法，
 * 交卷本身幂等（{@code WHERE status='IN_PROGRESS'} 条件更新），重复执行无副作用。
 * <p>
 * 任务异常必须捕获并记日志，不能让调度线程池因异常中断。
 */
@Component
public class ForceSubmitJob {

    private static final Logger log = LoggerFactory.getLogger(ForceSubmitJob.class);

    private final ExamPaperMapper examPaperMapper;
    /** 交卷服务由 M4 模块实现，用 ObjectProvider 注入以免实现缺失时影响容器启动 */
    private final ObjectProvider<PaperSubmitService> paperSubmitServiceProvider;

    @Autowired
    public ForceSubmitJob(ExamPaperMapper examPaperMapper,
                          ObjectProvider<PaperSubmitService> paperSubmitServiceProvider) {
        this.examPaperMapper = examPaperMapper;
        this.paperSubmitServiceProvider = paperSubmitServiceProvider;
    }

    /**
     * 超时强制交卷兜底：每分钟执行一次（cron 秒位为 0）。
     */
    @Scheduled(cron = "0 * * * * ?")
    public void run() {
        try {
            PaperSubmitService paperSubmitService = paperSubmitServiceProvider.getIfAvailable();
            if (paperSubmitService == null) {
                log.warn("交卷服务尚未就绪，跳过本次超时强制交卷");
                return;
            }
            LocalDateTime now = LocalDateTime.now();
            List<ExamPaper> expired = examPaperMapper.selectExpiredInProgress(now);
            if (expired == null || expired.isEmpty()) {
                return;
            }
            int submitted = 0;
            for (ExamPaper paper : expired) {
                try {
                    String reason = PaperDeadline.automaticReason(paper.getDeadlineAt(), paper.getExamEndAt(), now);
                    if (reason == null) continue;
                    paperSubmitService.submit(paper.getId(), reason);
                    submitted++;
                } catch (Exception e) {
                    // 单份试卷失败不影响其他试卷
                    log.error("超时强制交卷失败 paperId={} examId={} studentId={}",
                            paper.getId(), paper.getExamId(), paper.getStudentId(), e);
                }
            }
            log.info("超时强制交卷完成：扫描 {} 份，成功 {} 份", expired.size(), submitted);
        } catch (Exception e) {
            // 捕获全部异常，避免调度线程池中断
            log.error("超时强制交卷任务执行失败", e);
        }
    }
}

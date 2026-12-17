package com.exam.service.llm.impl;

import com.exam.common.BizException;
import com.exam.common.ErrorCode;
import com.exam.common.PaperStatus;
import com.exam.dto.llm.LlmBatchResult;
import com.exam.dto.llm.LlmFailedItem;
import com.exam.dto.llm.LlmOneResult;
import com.exam.entity.Exam;
import com.exam.entity.ExamPaper;
import com.exam.entity.ExamPaperQuestion;
import com.exam.mapper.ExamMapper;
import com.exam.mapper.ExamPaperMapper;
import com.exam.mapper.ExamPaperQuestionMapper;
import com.exam.service.llm.LlmConfigService;
import com.exam.service.llm.LlmGradeOutcome;
import com.exam.service.llm.LlmGradeService;
import com.exam.service.llm.LlmQuestionGrader;
import com.exam.service.llm.LlmRuntimeConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 大模型批改服务实现（docs/07 6.2、6.4）。
 * <p>
 * 批量批改：固定大小线程池（= max_concurrency）+ {@link Semaphore} 限流，
 * 每题独立事务，单题失败不影响其他题目；失败试卷标记
 * {@code exam_grade.llm_status = 'PARTIAL_FAILED'}（待人工批改）。
 */
@Service
public class LlmGradeServiceImpl implements LlmGradeService {

    private static final Logger log = LoggerFactory.getLogger(LlmGradeServiceImpl.class);

    private final ExamMapper examMapper;
    private final ExamPaperMapper examPaperMapper;
    private final ExamPaperQuestionMapper examPaperQuestionMapper;
    private final LlmConfigService llmConfigService;
    private final LlmQuestionGrader llmQuestionGrader;

    @Autowired
    public LlmGradeServiceImpl(ExamMapper examMapper,
                               ExamPaperMapper examPaperMapper,
                               ExamPaperQuestionMapper examPaperQuestionMapper,
                               LlmConfigService llmConfigService,
                               LlmQuestionGrader llmQuestionGrader) {
        this.examMapper = examMapper;
        this.examPaperMapper = examPaperMapper;
        this.examPaperQuestionMapper = examPaperQuestionMapper;
        this.llmConfigService = llmConfigService;
        this.llmQuestionGrader = llmQuestionGrader;
    }

    @Override
    public boolean isAvailable() {
        return llmConfigService.isAvailable();
    }

    // ================= 批量批改 =================

    @Override
    public LlmBatchResult gradeBatch(Long teacherId, Long examId, List<Long> paperIds) {
        Exam exam = requireOwnedExam(teacherId, examId);
        // 未配置 / 已禁用：直接 400，不发起任何外部请求
        LlmRuntimeConfig config = llmConfigService.requireActive();

        List<ExamPaper> papers = resolvePapers(exam.getId(), paperIds);
        LlmBatchResult result = new LlmBatchResult();
        result.setModel(config.getModel());
        if (papers.isEmpty()) {
            log.info("批量批改：考试 {} 没有可批改的已交卷试卷", examId);
            return result;
        }

        Map<Long, ExamPaper> paperMap = new LinkedHashMap<>();
        List<Long> targetPaperIds = new ArrayList<>();
        for (ExamPaper paper : papers) {
            paperMap.put(paper.getId(), paper);
            targetPaperIds.add(paper.getId());
        }

        List<ExamPaperQuestion> candidates =
                examPaperQuestionMapper.selectSubjectiveForBatch(targetPaperIds);

        // 过滤：模型已批改过的题目不重复调用（成本控制），教师已复核的由 SQL 排除
        List<ExamPaperQuestion> todo = new ArrayList<>();
        int skipped = 0;
        if (candidates != null) {
            for (ExamPaperQuestion q : candidates) {
                if (q.getAiScore() != null) {
                    skipped++;
                    continue;
                }
                todo.add(q);
            }
        }
        result.setSkipped(skipped);

        if (todo.isEmpty()) {
            log.info("批量批改：考试 {} 没有待批改的主观题（跳过 {} 题）", examId, skipped);
            return result;
        }

        int concurrency = Math.max(1, config.getMaxConcurrency());
        ExecutorService pool = Executors.newFixedThreadPool(concurrency, new NamedThreadFactory());
        Semaphore semaphore = new Semaphore(concurrency);
        List<Future<LlmGradeOutcome>> futures = new ArrayList<>(todo.size());

        try {
            for (ExamPaperQuestion q : todo) {
                Long paperQuestionId = q.getId();
                futures.add(pool.submit(() -> {
                    semaphore.acquire();
                    try {
                        return llmQuestionGrader.grade(paperQuestionId, config);
                    } finally {
                        semaphore.release();
                    }
                }));
            }

            // Submission order matches todo, even when a worker cannot return an outcome.
            for (int i = 0; i < futures.size(); i++) {
                LlmGradeOutcome outcome;
                try {
                    outcome = futures.get(i).get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("批量批改结果收集被中断", e);
                } catch (java.util.concurrent.ExecutionException | java.util.concurrent.CancellationException e) {
                    ExamPaperQuestion attempted = todo.get(i);
                    log.error("批量批改任务执行异常 examId={} paperQuestionId={}", examId, attempted.getId(), e);
                    outcome = LlmGradeOutcome.fail(attempted.getId(), attempted.getPaperId(), "批改任务执行异常");
                }
                result.setTotal(result.getTotal() + 1);
                if (outcome.isSuccess()) {
                    result.setSuccess(result.getSuccess() + 1);
                    result.getTokenUsage().add(outcome.getPromptTokens(),
                            outcome.getCompletionTokens(), outcome.getTotalTokens());
                } else {
                    result.setFailed(result.getFailed() + 1);
                    ExamPaper paper = outcome.getPaperId() == null ? null : paperMap.get(outcome.getPaperId());
                    result.getFailedList().add(LlmFailedItem.of(
                            outcome.getPaperQuestionId(),
                            paper == null ? null : paper.getStudentNo(),
                            outcome.getReason()));
                }
            }

        } finally {
            pool.shutdown();
        }

        log.info("批量批改完成 examId={} model={} total={} success={} failed={} skipped={} tokens={}",
                examId, config.getModel(), result.getTotal(), result.getSuccess(),
                result.getFailed(), result.getSkipped(), result.getTokenUsage().getTotal());
        return result;
    }

    // ================= 单题重新批改 =================

    @Override
    public LlmOneResult gradeOne(Long teacherId, Long paperQuestionId) {
        if (paperQuestionId == null) {
            throw BizException.badRequest("题目 ID 不能为空");
        }
        ExamPaperQuestion question = examPaperQuestionMapper.selectById(paperQuestionId);
        if (question == null) {
            throw BizException.notFound("题目不存在");
        }
        ExamPaper paper = examPaperMapper.selectById(question.getPaperId());
        if (paper == null) {
            throw BizException.notFound("试卷不存在");
        }
        requireOwnedExam(teacherId, paper.getExamId());

        if (question.getTeacherReviewed() != null && question.getTeacherReviewed() == 1) {
            throw BizException.conflict("该题已复核，请先撤销复核后再重新批改");
        }

        LlmRuntimeConfig config = llmConfigService.requireActive();
        LlmGradeOutcome outcome = llmQuestionGrader.grade(paperQuestionId, config);
        if (!outcome.isSuccess()) {
            throw new BizException(ErrorCode.SERVER_ERROR, "批改失败：" + outcome.getReason());
        }

        LlmOneResult result = new LlmOneResult();
        result.setPaperQuestionId(paperQuestionId);
        result.setAiScore(outcome.getAiScore());
        result.setAiComment(outcome.getAiComment());
        result.setModel(config.getModel());
        result.setActualModel(outcome.getActualModel());
        result.setCostMs(outcome.getCostMs());
        result.setTotalTokens(outcome.getTotalTokens());
        result.setEmptyAnswer(outcome.isEmptyAnswer());
        return result;
    }

    // ================= 内部工具 =================

    private Exam requireOwnedExam(Long teacherId, Long examId) {
        if (examId == null) {
            throw BizException.badRequest("考试 ID 不能为空");
        }
        Exam exam = examMapper.selectByIdAndTeacher(examId, teacherId);
        if (exam == null) {
            throw BizException.notFound("考试不存在或无权访问");
        }
        return exam;
    }

    /** 解析目标试卷：指定 paperIds 时必须属于该考试，否则取全班已交卷试卷 */
    private List<ExamPaper> resolvePapers(Long examId, List<Long> paperIds) {
        List<ExamPaper> all = examPaperMapper.selectByExamId(examId);
        List<ExamPaper> result = new ArrayList<>();
        if (all == null || all.isEmpty()) {
            return result;
        }
        if (paperIds == null || paperIds.isEmpty()) {
            for (ExamPaper paper : all) {
                if (PaperStatus.isSubmitted(paper.getStatus())) {
                    result.add(paper);
                }
            }
            return result;
        }
        Set<Long> wanted = new LinkedHashSet<>(paperIds);
        for (ExamPaper paper : all) {
            if (wanted.contains(paper.getId()) && PaperStatus.isSubmitted(paper.getStatus())) {
                result.add(paper);
            }
        }
        return result;
    }

    /** 批改线程命名，便于日志排查 */
    private static final class NamedThreadFactory implements ThreadFactory {
        private final AtomicInteger counter = new AtomicInteger(1);

        @Override
        public Thread newThread(Runnable r) {
            Thread thread = new Thread(r, "llm-grade-" + counter.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        }
    }
}

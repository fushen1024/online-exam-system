package com.exam.service.llm;

import com.exam.common.AnswerForm;
import com.exam.common.Constants;
import com.exam.common.PaperStatus;
import com.exam.entity.ExamPaper;
import com.exam.entity.ExamPaperQuestion;
import com.exam.mapper.ExamPaperMapper;
import com.exam.mapper.ExamPaperQuestionMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 单题批改器（docs/07 6.1）。
 * <p>
 * <b>本类不开事务</b>：模型调用可能耗时数十秒，不能占着数据库连接；
 * 写库交给 {@link LlmGradeWriter}（独立事务）。
 * <p>
 * 流程：校验 answer_form=TEXT 且试卷已提交 → 校验 teacher_reviewed=0 →
 * 读快照与作答 → 空作答直接 0 分（不调用模型）→ 组装 Prompt → 调用（含重试）→
 * 解析 → 校验分数 → 写 ai_score / ai_comment 与 got_score。
 */
@Service
public class LlmQuestionGrader {

    private static final Logger log = LoggerFactory.getLogger(LlmQuestionGrader.class);

    /** 日志中学生作答的预览长度（禁止打印完整作答） */
    private static final int ANSWER_PREVIEW = 50;
    /** 原始返回内容日志截断长度 */
    private static final int RAW_LOG_MAX = 2000;
    /** 网络 / 5xx 退避（毫秒） */
    private static final long[] BACKOFF_NETWORK = {2000L, 4000L};
    /** 429 退避（毫秒） */
    private static final long[] BACKOFF_RATE_LIMIT = {5000L, 10000L};
    /** 解析失败 / 分数越界退避（毫秒） */
    private static final long BACKOFF_ONCE = 1000L;

    private final ExamPaperQuestionMapper examPaperQuestionMapper;
    private final ExamPaperMapper examPaperMapper;
    private final LlmClient llmClient;
    private final LlmConfigService llmConfigService;
    private final LlmGradeWriter llmGradeWriter;

    @Autowired
    public LlmQuestionGrader(ExamPaperQuestionMapper examPaperQuestionMapper,
                             ExamPaperMapper examPaperMapper,
                             LlmClient llmClient,
                             LlmConfigService llmConfigService,
                             LlmGradeWriter llmGradeWriter) {
        this.examPaperQuestionMapper = examPaperQuestionMapper;
        this.examPaperMapper = examPaperMapper;
        this.llmClient = llmClient;
        this.llmConfigService = llmConfigService;
        this.llmGradeWriter = llmGradeWriter;
    }

    /**
     * 批改一道主观题。
     *
     * @param paperQuestionId 试卷题目 ID
     * @param config          运行时配置（模型名、超时等）
     * @return 批改结果，失败时 {@code success=false} 且带原因
     */
    public LlmGradeOutcome grade(Long paperQuestionId, LlmRuntimeConfig config) {
        ExamPaperQuestion question = examPaperQuestionMapper.selectById(paperQuestionId);
        if (question == null) {
            return LlmGradeOutcome.fail(paperQuestionId, null, "题目不存在");
        }
        Long paperId = question.getPaperId();

        ExamPaper paper = examPaperMapper.selectById(paperId);
        if (paper == null) {
            return LlmGradeOutcome.fail(paperQuestionId, paperId, "试卷不存在");
        }
        if (!PaperStatus.isSubmitted(paper.getStatus())) {
            return LlmGradeOutcome.fail(paperQuestionId, paperId, "试卷尚未提交，不能批改");
        }
        if (!AnswerForm.TEXT.equals(question.getAnswerForm())) {
            return LlmGradeOutcome.fail(paperQuestionId, paperId, "仅主观题支持大模型批改");
        }
        // 教师已复核的题目不覆盖（docs/07 7.2）
        if (question.getTeacherReviewed() != null && question.getTeacherReviewed() == 1) {
            return LlmGradeOutcome.fail(paperQuestionId, paperId, "教师已复核，跳过");
        }

        String answer = findAnswerText(paperId, paperQuestionId);
        BigDecimal fullScore = question.getScore() == null ? BigDecimal.ZERO : question.getScore();
        log.info("开始批改主观题 paperQuestionId={} model={} 满分={} 作答前{}字={}",
                paperQuestionId, config.getModel(), fullScore.toPlainString(),
                ANSWER_PREVIEW, previewAnswer(answer));

        // 空作答：直接判 0 分，不调用模型（省成本）
        if (answer == null || answer.isBlank()) {
            LlmGradeOutcome outcome = new LlmGradeOutcome();
            outcome.setPaperQuestionId(paperQuestionId);
            outcome.setPaperId(paperId);
            outcome.setSuccess(true);
            outcome.setEmptyAnswer(true);
            outcome.setAiScore(BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP));
            outcome.setAiComment("未作答");
            outcome.setModel(config.getModel());
            llmGradeWriter.saveResult(paperQuestionId, paperId, outcome.getAiScore(), outcome.getAiComment());
            log.info("主观题空作答直接判 0 分 paperQuestionId={} model={}", paperQuestionId, config.getModel());
            return outcome;
        }

        LlmRequest request = new LlmRequest();
        request.setModel(config.getModel());
        request.setTemperature(config.getTemperature());
        request.setMaxTokens(config.getMaxTokens());
        request.setTimeoutSeconds(config.getTimeoutSeconds());
        request.addMessage("system", LlmPromptBuilder.systemPrompt(fullScore));
        request.addMessage("user", LlmPromptBuilder.userPrompt(
                question.getStemSnapshot(), question.getReferenceSnapshot(),
                question.getRubricSnapshot(), fullScore, answer));

        int retryTimes = llmConfigService.getRetryTimes();
        try {
            GradedAnswer graded = callWithRetry(request, fullScore, retryTimes);

            llmGradeWriter.saveResult(paperQuestionId, paperId, graded.score, graded.comment);

            LlmGradeOutcome outcome = new LlmGradeOutcome();
            outcome.setPaperQuestionId(paperQuestionId);
            outcome.setPaperId(paperId);
            outcome.setSuccess(true);
            outcome.setAiScore(graded.score);
            outcome.setAiComment(graded.comment);
            outcome.setModel(config.getModel());
            outcome.setActualModel(graded.actualModel);
            outcome.setCostMs(graded.costMs);
            outcome.setPromptTokens(graded.promptTokens);
            outcome.setCompletionTokens(graded.completionTokens);
            outcome.setTotalTokens(graded.totalTokens);
            return outcome;
        } catch (LlmException e) {
            log.warn("主观题批改失败 paperQuestionId={} model={} type={} reason={}",
                    paperQuestionId, config.getModel(), e.getType(), e.getMessage());
            try {
                llmGradeWriter.markFailedIfUngraded(paperQuestionId, paperId);
            } catch (RuntimeException statusError) {
                log.error("无法记录待人工批改状态 paperQuestionId={}", paperQuestionId, statusError);
            }
            return LlmGradeOutcome.fail(paperQuestionId, paperId, e.getMessage());
        } catch (RuntimeException e) {
            log.error("主观题批改异常 paperQuestionId={} model={}", paperQuestionId, config.getModel(), e);
            return LlmGradeOutcome.fail(paperQuestionId, paperId, "批改过程出现异常：" + e.getMessage());
        }
    }

    // ================= 调用与重试 =================

    /**
     * 调用模型并按失败类型重试（docs/07 6.3）。
     * <ul>
     *   <li>超时 / 网络 / 5xx：重试 N 次，2s → 4s</li>
     *   <li>429：重试 N 次，5s → 10s</li>
     *   <li>解析失败：重试 1 次，1s</li>
     *   <li>分数越界：重试 1 次，1s</li>
     *   <li>401 / 余额不足 / 模型名无效：不重试</li>
     * </ul>
     */
    private GradedAnswer callWithRetry(LlmRequest request, BigDecimal fullScore, int retryTimes)
            throws LlmException {
        RetryState state = new RetryState();

        int promptTokens = 0;
        int completionTokens = 0;
        int totalTokens = 0;
        long costMs = 0L;
        String actualModel = null;

        while (true) {
            LlmResponse response;
            try {
                response = llmClient.chat(request);
            } catch (LlmException e) {
                long backoff = nextBackoff(e, retryTimes, state);
                if (backoff < 0) {
                    throw e;
                }
                log.warn("大模型调用失败，准备重试 type={} reason={} backoffMs={}",
                        e.getType(), e.getMessage(), backoff);
                sleep(backoff);
                continue;
            }

            promptTokens += response.getPromptTokens();
            completionTokens += response.getCompletionTokens();
            totalTokens += response.getTotalTokens();
            costMs += response.getCostMs();
            actualModel = response.getActualModel();

            log.info("模型返回 model={} actualModel={} costMs={} tokens={} raw={}",
                    request.getModel(), actualModel, response.getCostMs(),
                    response.getTotalTokens(), previewRaw(response.getContent()));

            try {
                LlmParsedResult parsed = LlmResponseParser.parse(response.getContent());
                BigDecimal score = validateScore(parsed.getScore(), fullScore);
                String comment = truncateComment(parsed.getComment());

                GradedAnswer graded = new GradedAnswer();
                graded.score = score;
                graded.comment = comment;
                graded.actualModel = actualModel;
                graded.costMs = costMs;
                graded.promptTokens = promptTokens;
                graded.completionTokens = completionTokens;
                graded.totalTokens = totalTokens;
                return graded;
            } catch (LlmParseException e) {
                if (state.parse >= 1) {
                    throw e;
                }
                state.parse++;
                log.warn("模型返回解析失败，重试一次：{}", e.getMessage());
                sleep(BACKOFF_ONCE);
            } catch (LlmInvalidScoreException e) {
                if (state.score >= 1) {
                    throw e;
                }
                state.score++;
                log.warn("模型返回分数越界，重试一次：{}", e.getMessage());
                sleep(BACKOFF_ONCE);
            }
        }
    }

    /** 返回下一次退避时长（毫秒），-1 表示不再重试 */
    private long nextBackoff(LlmException e, int retryTimes, RetryState state) {
        switch (e.getType()) {
            case TIMEOUT:
            case NETWORK:
            case SERVER:
                if (state.network < retryTimes) {
                    return BACKOFF_NETWORK[Math.min(state.network++, BACKOFF_NETWORK.length - 1)];
                }
                return -1;
            case RATE_LIMIT:
                if (state.rate < retryTimes) {
                    return BACKOFF_RATE_LIMIT[Math.min(state.rate++, BACKOFF_RATE_LIMIT.length - 1)];
                }
                return -1;
            case PARSE:
                // 客户端层面的返回格式错误（缺 choices / 内容为空）：同样重试 1 次
                if (state.parse < 1) {
                    state.parse++;
                    return BACKOFF_ONCE;
                }
                return -1;
            default:
                // AUTH / BAD_REQUEST / INSUFFICIENT_BALANCE / INVALID_SCORE / UNKNOWN：不重试
                return -1;
        }
    }

    /** 各失败类型的已重试次数 */
    private static final class RetryState {
        private int network;
        private int rate;
        private int parse;
        private int score;
    }

    /** 分数硬校验：必须落在 [0, 满分] 内，保留一位小数（docs/07 5.3） */
    private BigDecimal validateScore(BigDecimal score, BigDecimal fullScore) throws LlmInvalidScoreException {
        if (score == null
                || score.compareTo(BigDecimal.ZERO) < 0
                || score.compareTo(fullScore) > 0) {
            throw new LlmInvalidScoreException("模型返回分数越界：" + score + "（满分 " + fullScore.toPlainString() + "）");
        }
        return score.setScale(1, RoundingMode.HALF_UP);
    }

    /** 评语超过 500 字符时截断并加「…」（总长不超过 500，适配 varchar(500)） */
    private String truncateComment(String comment) {
        if (comment == null) {
            return null;
        }
        String trimmed = comment.trim();
        if (trimmed.length() <= Constants.LLM_COMMENT_MAX_CHARS) {
            return trimmed;
        }
        return trimmed.substring(0, Constants.LLM_COMMENT_MAX_CHARS - 1) + "…";
    }

    private String findAnswerText(Long paperId, Long paperQuestionId) {
        List<ExamPaperQuestion> questions = examPaperQuestionMapper.selectByPaperId(paperId);
        if (questions == null) {
            return null;
        }
        for (ExamPaperQuestion q : questions) {
            if (paperQuestionId.equals(q.getId())) {
                return q.getAnswerText();
            }
        }
        return null;
    }

    private void sleep(long millis) throws LlmException {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LlmException(LlmException.Type.UNKNOWN, "批改任务被中断");
        }
    }

    /** 日志安全：学生作答只打印前 50 字符 */
    static String previewAnswer(String answer) {
        if (answer == null) {
            return "";
        }
        String flat = answer.replaceAll("\\s+", " ");
        return flat.length() > ANSWER_PREVIEW ? flat.substring(0, ANSWER_PREVIEW) + "…" : flat;
    }

    /** 日志安全：模型原始返回截断至 2000 字符 */
    static String previewRaw(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.length() > RAW_LOG_MAX ? raw.substring(0, RAW_LOG_MAX) + "…" : raw;
    }

    /** 内部：一次成功批改的结果 */
    private static final class GradedAnswer {
        private BigDecimal score;
        private String comment;
        private String actualModel;
        private long costMs;
        private int promptTokens;
        private int completionTokens;
        private int totalTokens;
    }
}

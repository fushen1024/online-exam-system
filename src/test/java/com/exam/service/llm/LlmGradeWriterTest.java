package com.exam.service.llm;

import com.exam.entity.ExamPaper;
import com.exam.entity.ExamPaperQuestion;
import com.exam.mapper.ExamGradeMapper;
import com.exam.mapper.ExamPaperMapper;
import com.exam.mapper.ExamPaperQuestionMapper;
import com.exam.service.grade.GradeAggregator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LlmGradeWriterTest {
    @Test
    void lateFailureDoesNotDowngradeCompletedPaper() throws Exception {
        assertFailureRecording(0, Arrays.asList("lock", "read"));
    }

    @Test
    void pendingPaperIsMarkedFailedAfterLock() throws Exception {
        assertFailureRecording(1, Arrays.asList("lock", "read", "mark"));
    }

    @Test
    void aiScoreWritesAndAggregationFollowPaperLock() {
        List<String> calls = new ArrayList<>();
        ExamPaperMapper papers = mapper(ExamPaperMapper.class, method -> {
            assertEquals("selectByIdForUpdate", method);
            calls.add("lock");
            return new ExamPaper();
        });
        ExamPaperQuestionMapper questions = mapper(ExamPaperQuestionMapper.class, method -> {
            calls.add(method);
            return 1;
        });
        GradeAggregator aggregate = new GradeAggregator(papers, questions, null) {
            @Override
            public com.exam.entity.ExamGrade recalc(Long paperId) {
                assertEquals(1L, paperId);
                calls.add("aggregate");
                return null;
            }
        };
        new LlmGradeWriter(papers, null, questions, aggregate)
                .saveResult(10L, 1L, BigDecimal.ONE, "test");
        assertEquals(Arrays.asList("lock", "updateAiResult", "updateGotScoreIfNotReviewed", "aggregate"), calls);
    }

    @Test
    void terminalModelFailureMarksIncompleteQuestionForManualGrading() {
        List<String> calls = new ArrayList<>();
        ExamPaper paper = new ExamPaper();
        paper.setStatus("SUBMITTED");
        ExamPaperQuestion question = new ExamPaperQuestion();
        question.setId(10L);
        question.setPaperId(1L);
        question.setAnswerForm("TEXT");
        question.setAnswerText("test answer");
        ExamPaperMapper papers = mapper(ExamPaperMapper.class, method -> {
            if ("selectByIdForUpdate".equals(method)) calls.add("lock");
            return paper;
        });
        ExamPaperQuestionMapper questions = mapper(ExamPaperQuestionMapper.class, method ->
                "selectByPaperId".equals(method) ? Arrays.asList(question) : question);
        ExamGradeMapper grades = mapper(ExamGradeMapper.class, method -> {
            calls.add(method);
            return 1;
        });
        LlmClient unavailable = request -> { throw new LlmException(LlmException.Type.AUTH, "simulated failure"); };
        LlmRuntimeConfig config = new LlmRuntimeConfig();
        LlmGradeWriter writer = new LlmGradeWriter(papers, grades, questions, null);
        LlmQuestionGrader grader = new LlmQuestionGrader(questions, papers, unavailable,
                mapper(LlmConfigService.class, method -> 0), writer);
        assertEquals(false, grader.grade(10L, config).isSuccess());
        assertEquals(Arrays.asList("lock", "updateLlmStatus"), calls);
    }

    private void assertFailureRecording(int pending, List<String> expected) throws Exception {
        List<String> calls = new ArrayList<>();
        ExamPaperMapper papers = mapper(ExamPaperMapper.class, method -> {
            assertEquals("selectByIdForUpdate", method);
            calls.add("lock");
            return new ExamPaper();
        });
        ExamPaperQuestionMapper questions = mapper(ExamPaperQuestionMapper.class, method -> {
            assertEquals("selectById", method);
            calls.add("read");
            ExamPaperQuestion question = new ExamPaperQuestion();
            question.setPaperId(1L);
            question.setAnswerForm("TEXT");
            if (pending == 0) question.setGotScore(BigDecimal.ONE);
            return question;
        });
        ExamGradeMapper grades = mapper(ExamGradeMapper.class, method -> {
            assertEquals("updateLlmStatus", method);
            calls.add("mark");
            return 1;
        });
        LlmGradeWriter writer = new LlmGradeWriter(papers, grades, questions, null);
        writer.markFailedIfUngraded(10L, 1L);
        assertEquals(expected, calls);
    }

    private static <T> T mapper(Class<T> type, Function<String, Object> handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, arguments) -> handler.apply(method.getName())));
    }
}

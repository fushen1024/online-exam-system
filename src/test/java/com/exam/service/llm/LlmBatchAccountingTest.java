package com.exam.service.llm;

import com.exam.dto.llm.LlmBatchResult;
import com.exam.entity.Exam;
import com.exam.entity.ExamPaper;
import com.exam.entity.ExamPaperQuestion;
import com.exam.mapper.ExamMapper;
import com.exam.mapper.ExamPaperMapper;
import com.exam.mapper.ExamPaperQuestionMapper;
import com.exam.service.llm.impl.LlmGradeServiceImpl;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LlmBatchAccountingTest {
    @Test
    void exceptionalWorkerCountsOnceAndKeepsItsQuestionAndStudent() {
        Exam exam = new Exam();
        exam.setId(7L);
        ExamPaper paper = new ExamPaper();
        paper.setId(80L);
        paper.setStatus("SUBMITTED");
        paper.setStudentNo("synthetic-student");
        ExamPaperQuestion good = question(1001L, 80L);
        ExamPaperQuestion bad = question(1002L, 80L);
        LlmRuntimeConfig config = new LlmRuntimeConfig();
        config.setMaxConcurrency(2);
        LlmQuestionGrader grader = new LlmQuestionGrader(null, null, null, null, null) {
            @Override public LlmGradeOutcome grade(Long id, LlmRuntimeConfig unused) {
                if (bad.getId().equals(id)) throw new IllegalStateException("synthetic worker failure");
                LlmGradeOutcome out = new LlmGradeOutcome();
                out.setPaperQuestionId(id);
                out.setPaperId(80L);
                out.setSuccess(true);
                return out;
            }
        };
        LlmGradeServiceImpl service = new LlmGradeServiceImpl(
                stub(ExamMapper.class, "selectByIdAndTeacher", exam),
                stub(ExamPaperMapper.class, "selectByExamId", Collections.singletonList(paper)),
                stub(ExamPaperQuestionMapper.class, "selectSubjectiveForBatch", Arrays.asList(good, bad)),
                stub(LlmConfigService.class, "requireActive", config),
                grader);
        LlmBatchResult result = service.gradeBatch(5L, 7L, null);
        assertEquals(2, result.getTotal());
        assertEquals(1, result.getSuccess());
        assertEquals(1, result.getFailed());
        assertEquals(1, result.getFailedList().size());
        assertEquals(1002L, result.getFailedList().get(0).getPaperQuestionId());
        assertEquals("synthetic-student", result.getFailedList().get(0).getStudentNo());
    }

    private static ExamPaperQuestion question(long id, long paperId) {
        ExamPaperQuestion q = new ExamPaperQuestion();
        q.setId(id);
        q.setPaperId(paperId);
        return q;
    }

    private static <T> T stub(Class<T> type, String allowedMethod, Object value) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (p, method, args) -> {
                    assertEquals(allowedMethod, method.getName());
                    return value;
                }));
    }
}

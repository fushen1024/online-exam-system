package com.exam.service.studentexam;

import com.exam.common.BizException;
import com.exam.common.ExamStatus;
import com.exam.common.PaperStatus;
import com.exam.dto.studentexam.SaveAnswerRequest;
import com.exam.entity.Exam;
import com.exam.entity.ExamPaper;
import com.exam.entity.ExamPaperQuestion;
import com.exam.mapper.ExamAnswerMapper;
import com.exam.mapper.ExamMapper;
import com.exam.mapper.ExamPaperMapper;
import com.exam.mapper.ExamPaperQuestionMapper;
import com.exam.service.paper.PaperSubmitService;
import com.exam.service.proctor.ProctorService;
import com.exam.service.studentexam.impl.StudentExamServiceImpl;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

class ExamDeadlineRegressionTest {
    private static final long STUDENT = 1L, PAPER = 2L, EXAM = 3L, QUESTION = 4L;
    private final ExamPaper paper = new ExamPaper();
    private final Exam exam = new Exam();
    private final AtomicInteger updates = new AtomicInteger();
    private final AtomicReference<String> reason = new AtomicReference<>();

    ExamDeadlineRegressionTest() {
        paper.setId(PAPER);
        paper.setExamId(EXAM);
        paper.setStudentId(STUDENT);
        paper.setStatus(PaperStatus.IN_PROGRESS);
        paper.setDeadlineAt(LocalDateTime.now().plusMinutes(15));
        exam.setId(EXAM);
        exam.setStatus(ExamStatus.ONGOING);
        exam.setEndTime(LocalDateTime.now().plusHours(1));
    }

    @SuppressWarnings("unchecked")
    private static <T> T stub(Class<T> type, Function<String,Object> handler) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (instance, method, args) -> handler.apply(method.getName()));
    }

    private StudentExamService service() {
        ExamPaperQuestion question = new ExamPaperQuestion();
        question.setId(QUESTION);
        question.setPaperId(PAPER);
        question.setAnswerForm("TEXT");
        PaperSubmitService submit = (id, kind) -> {
            reason.set(kind);
            paper.setSubmitType(kind);
            paper.setStatus(PaperStatus.SUBMIT_MANUAL.equals(kind) ? PaperStatus.SUBMITTED : PaperStatus.FORCE_SUBMITTED);
            return paper;
        };
        return new StudentExamServiceImpl(stub(ExamMapper.class, n -> exam),
                stub(ExamPaperMapper.class, n -> n.startsWith("select") ? paper : 1),
                stub(ExamPaperQuestionMapper.class, n -> n.startsWith("count") ? 1 : question),
                stub(ExamAnswerMapper.class, n -> updates.incrementAndGet()),
                null, null, submit, stub(ProctorService.class, n -> null));
    }

    private SaveAnswerRequest request() {
        SaveAnswerRequest req = new SaveAnswerRequest();
        req.setPaperQuestionId(QUESTION);
        req.setAnswerText("an ordinary answer");
        return req;
    }

    @Test void earlyEndRejectsAnswerWithoutWriting() {
        exam.setEndTime(LocalDateTime.now().minusSeconds(3));
        assertThrows(BizException.class, () -> service().saveAnswer(STUDENT, PAPER, request()));
        assertEquals(0, updates.get());
    }

    @Test void earlyEndFollowsTeacherSubmissionReason() {
        exam.setEndTime(LocalDateTime.now().minusSeconds(3));
        service().submitPaper(STUDENT, PAPER);
        assertEquals(PaperStatus.SUBMIT_TEACHER_FORCE, reason.get());
    }

    @Test void elapsedPersonalDeadlineIsTimeout() {
        paper.setDeadlineAt(LocalDateTime.now().minusSeconds(3));
        service().submitPaper(STUDENT, PAPER);
        assertEquals(PaperStatus.SUBMIT_TIMEOUT, reason.get());
    }

    @Test void existingPaperCanResumeWithoutCurrentClassMembership() {
        var result = service().startExam(STUDENT, EXAM);
        assertEquals(PAPER, result.getPaperId());
        assertTrue(result.isResumed());
        assertFalse(result.isFinished());
    }

    @Test void returningAfterEarlyEndSettlesTheExistingPaper() {
        exam.setStatus(ExamStatus.ENDED);
        exam.setEndTime(LocalDateTime.now().minusSeconds(3));
        var result = service().startExam(STUDENT, EXAM);
        assertEquals(PAPER, result.getPaperId());
        assertTrue(result.isFinished());
        assertEquals(PaperStatus.SUBMIT_TEACHER_FORCE, reason.get());
    }

    @Test void normalSaveAndManualSubmitStillWork() {
        StudentExamService svc = service();
        assertNotNull(svc.saveAnswer(STUDENT, PAPER, request()));
        assertEquals(1, updates.get());
        svc.submitPaper(STUDENT, PAPER);
        assertEquals(PaperStatus.SUBMIT_MANUAL, reason.get());
    }
}


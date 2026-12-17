package com.exam.service.studentexam;
import com.exam.common.*;
import com.exam.entity.*;
import com.exam.mapper.*;
import com.exam.service.paper.PaperGenerateService;
import com.exam.service.proctor.ProctorService;
import com.exam.service.studentexam.impl.StudentExamServiceImpl;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.BiFunction;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ExamStartRegressionTest {
    private final Exam current = exam(1L);
    private final Exam previous = exam(2L);
    private final ExamPaper active = new ExamPaper();
    private final ExamPaper old = new ExamPaper();
    private List<ExamPaper> other = List.of();

    ExamStartRegressionTest() {
        active.setId(4L);
        active.setStatus(PaperStatus.IN_PROGRESS);
        old.setExamId(2L);
        old.setDeadlineAt(LocalDateTime.now().plusMinutes(30));
    }

    private static Exam exam(long id) {
        Exam exam = new Exam();
        exam.setId(id); exam.setClassId(5L); exam.setStatus(ExamStatus.ONGOING);
        exam.setStartTime(LocalDateTime.now().minusHours(1));
        exam.setEndTime(LocalDateTime.now().plusHours(1));
        return exam;
    }

    @Test void startsWithoutLocationWhenNoSiteConfigured() {
        assertEquals(4L, service().startExam(3L, 1L).getPaperId());
    }

    @Test void configuredSiteStillRequiresCheck() {
        current.setLatitude(BigDecimal.ONE); current.setLongitude(BigDecimal.ONE);
        assertThrows(BizException.class, () -> service().startExam(3L, 1L));
    }

    @Test void expiredOtherExamDoesNotBlockStart() {
        other = List.of(old);
        previous.setEndTime(LocalDateTime.now().minusSeconds(10));
        assertEquals(4L, service().startExam(3L, 1L).getPaperId());
    }

    @Test void genuinelyActiveOtherExamStillBlocks() {
        other = List.of(old);
        assertThrows(BizException.class, () -> service().startExam(3L, 1L));
    }

    @Test void precheckRecognizesTeacherReleaseBeforePaperExists() {
        current.setLatitude(BigDecimal.ONE); current.setLongitude(BigDecimal.ONE);
        var info = service(true).getCheckInfo(3L, 1L);
        assertTrue(info.isLocationReady());
        assertEquals(Integer.valueOf(1), info.getLocationBypass());
        assertNull(info.getLocationPassed(), "An exemption is not a GPS reading");
    }

    @Test void noOtherStudentOrExamInheritsTheRelease() {
        current.setLatitude(BigDecimal.ONE); current.setLongitude(BigDecimal.ONE);
        previous.setLatitude(BigDecimal.ONE); previous.setLongitude(BigDecimal.ONE);
        var service = service(true);
        assertFalse(service.getCheckInfo(6L, 1L).isLocationReady());
        assertFalse(service.getCheckInfo(3L, 2L).isLocationReady());
        assertFalse(service(false).getCheckInfo(3L, 1L).isLocationReady());
    }

    private StudentExamService service() { return service(false); }

    private StudentExamService service(boolean hasRelease) {
        return new StudentExamServiceImpl(
            stub(ExamMapper.class, (name, args) -> Long.valueOf(1L).equals(args[0]) ? current : previous),
            stub(ExamPaperMapper.class, (name, args) -> switch (name) {
                case "selectByExamAndStudent" -> null;
                case "selectInProgressByStudent" -> other;
                case "updateLastActive" -> 1;
                default -> throw new AssertionError("Unexpected paper mapper method " + name);
            }), stub(ExamPaperQuestionMapper.class, (name, args) -> 0), null,
            stub(ClassQueryMapper.class, (name, args) -> 1),
            stub(PaperGenerateService.class, (name, args) -> active), null,
            stub(ProctorService.class, (name, args) -> name.equals("hasBypassMarker") ? (hasRelease && Long.valueOf(1L).equals(args[0]) && Long.valueOf(3L).equals(args[1])) : null));
    }

    private static <T> T stub(Class<T> type, BiFunction<String, Object[], Object> r) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
            (proxy, method, args) -> r.apply(method.getName(), args)));
    }
}


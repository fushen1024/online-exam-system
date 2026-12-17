package com.exam.mapper;

import com.exam.entity.ExamPaper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 学生试卷实例 Mapper（共享核心）。
 * <p>
 * 交卷必须使用 {@link #updateSubmitConditional}，靠 {@code WHERE status='IN_PROGRESS'}
 * 保证主动交卷 / 超时 / 切屏超限 / 教师强制四条路径只有一方生效。
 */
public interface ExamPaperMapper {

    int insert(ExamPaper paper);

    ExamPaper selectById(@Param("id") Long id);

    /** Used by short write transactions to serialize saves, submission and grading per paper. */
    ExamPaper selectByIdForUpdate(@Param("id") Long id);

    ExamPaper selectByExamAndStudent(@Param("examId") Long examId, @Param("studentId") Long studentId);

    /** 监考看板：某场考试全部试卷（含学生信息） */
    List<ExamPaper> selectByExamId(@Param("examId") Long examId);

    /** 强制交卷扫描 */
    List<ExamPaper> selectExpiredInProgress(@Param("now") LocalDateTime now);

    /** 学生其他进行中的考试（时间冲突校验） */
    List<ExamPaper> selectInProgressByStudent(@Param("studentId") Long studentId);

    /** 条件更新交卷状态，返回影响行数：1=本次生效，0=已被其他路径提交 */
    int updateSubmitConditional(@Param("id") Long id,
                                @Param("newStatus") String newStatus,
                                @Param("submitType") String submitType);

    /** 服务端累加切屏次数，返回影响行数 */
    int incrementSwitchCount(@Param("id") Long id);

    int incrementFullscreenExitCount(@Param("id") Long id);

    int incrementMultiTabCount(@Param("id") Long id);

    int updateLocation(@Param("id") Long id,
                       @Param("passed") Integer passed,
                       @Param("lat") BigDecimal lat,
                       @Param("lng") BigDecimal lng,
                       @Param("accuracy") BigDecimal accuracy,
                       @Param("distance") BigDecimal distance);

    int updateLocationBypass(@Param("id") Long id, @Param("bypass") Integer bypass);

    int updateDeviceFlags(@Param("id") Long id,
                          @Param("recordEnabled") Integer recordEnabled,
                          @Param("cameraEnabled") Integer cameraEnabled);

    int updateLastActive(@Param("id") Long id);

    /** 已答题数 */
    int countAnswered(@Param("paperId") Long paperId);

    /** 某场考试已提交试卷数 */
    int countSubmittedByExam(@Param("examId") Long examId);

    /** 某场考试试卷总数 */
    int countByExam(@Param("examId") Long examId);

    List<ExamPaper> selectByExamIds(@Param("examIds") List<Long> examIds);

    List<ExamPaper> selectOwnedByExamIds(@Param("studentId") Long studentId,
                                       @Param("examIds") List<Long> examIds);
}

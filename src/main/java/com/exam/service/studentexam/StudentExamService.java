package com.exam.service.studentexam;

import com.exam.dto.studentexam.ExamCheckVO;
import com.exam.dto.studentexam.ExamResultVO;
import com.exam.dto.studentexam.ExamStartResult;
import com.exam.dto.studentexam.LocationCheckResult;
import com.exam.dto.studentexam.PaperVO;
import com.exam.dto.studentexam.SaveAnswerRequest;
import com.exam.dto.studentexam.SaveAnswerResult;
import com.exam.dto.studentexam.StudentExamListVO;
import com.exam.dto.studentexam.SubmitResult;
import com.exam.entity.ExamPaper;

/**
 * 学生端作答服务（F-93 ~ F-99）。
 * <p>
 * <b>安全红线</b>：
 * <ul>
 *   <li>所有方法必须带 {@code studentId} 条件，校验 {@code paper.student_id == 当前用户}</li>
 *   <li>返回给学生的题目严禁包含 {@code answerSnapshot} / {@code referenceSnapshot} /
 *       {@code rubricSnapshot} / {@code analysisSnapshot}</li>
 *   <li>计时完全以服务端 {@code exam_paper.deadline_at} 为准</li>
 * </ul>
 */
public interface StudentExamService {

    /** 我的考试三栏列表（待参加 / 进行中 / 已结束） */
    StudentExamListVO listMyExams(Long studentId);

    /** 设备自检页所需的考试信息（含本人试卷与定位状态） */
    ExamCheckVO getCheckInfo(Long studentId, Long examId);

    /**
     * 上报定位并由服务端做 Haversine 判定（docs/05 3.3）。
     * <p>
     * 判定顺序：distance ≤ radius → OK；accuracy &gt; 50 → LOW_ACCURACY（提示重试）；
     * 否则 OUT_OF_RANGE。每次校验都留痕（exam_paper + proctor_log）。
     */
    LocationCheckResult checkLocation(Long studentId, Long examId,
                                      double latitude, double longitude, double accuracy);

    /**
     * 开始考试（生成试卷实例 + 启动监考），docs/04 6.1。
     * <p>
     * 前置校验按顺序：考试存在且 ONGOING → 学生属于班级 → 时间窗 → 已有实例走续答分支
     * → 无其他进行中的考试 → 定位已通过或教师已放行。
     */
    ExamStartResult startExam(Long studentId, Long examId);

    /** 获取试卷内容（不含答案类字段） */
    PaperVO getPaper(Long studentId, Long paperId);

    /** 自动保存答案（幂等 upsert），试卷已交卷返回 409 */
    SaveAnswerResult saveAnswer(Long studentId, Long paperId, SaveAnswerRequest request);

    /** 主动交卷（幂等：已交卷直接返回原结果） */
    SubmitResult submitPaper(Long studentId, Long paperId);

    /** 考试结果页数据 */
    ExamResultVO getResult(Long studentId, Long paperId);

    /** 校验试卷归属当前学生，不存在或越权抛 404 / 403 */
    ExamPaper requireOwnedPaper(Long studentId, Long paperId);
}

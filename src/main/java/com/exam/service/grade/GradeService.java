package com.exam.service.grade;

import com.exam.dto.grade.GradeRowVO;
import com.exam.dto.grade.GradeStatVO;
import com.exam.dto.grade.PaperGradeDetailVO;
import com.exam.dto.grade.PublishResult;
import com.exam.dto.grade.ReviewRequest;
import com.exam.dto.grade.StudentGradeVO;

import java.io.OutputStream;
import java.util.List;

/**
 * 批改与成绩服务（F-80 ~ F-87、F-100）。
 * <p>
 * 教师端所有方法强制校验 {@code exam.teacher_id == 当前教师}；
 * 学生端强制校验 {@code paper.student_id == 当前学生} 且成绩已发布。
 */
public interface GradeService {

    // ================= 教师端 =================

    /** 成绩列表：学号、姓名、客观分、主观分、总分、切屏次数 */
    List<GradeRowVO> listGrades(Long teacherId, Long examId);

    /** 某学生答卷详情（含逐题），供复核界面使用 */
    PaperGradeDetailVO getPaperDetail(Long teacherId, Long paperId);

    /** 教师复核 / 修改分数：写 got_score + teacher_comment + teacher_reviewed=1，并重新汇总 */
    void review(Long teacherId, ReviewRequest request);

    /** 撤销复核：teacher_reviewed 置 0，重新汇总 */
    void cancelReview(Long teacherId, Long paperQuestionId);

    /** 成绩统计：平均分、最高/最低分、及格率、各题正确率、错题榜 */
    GradeStatVO stat(Long teacherId, Long examId);

    /** 发布成绩（事务）：置 grade_published=1 并向班级全体学生推送成绩通知 */
    PublishResult publish(Long teacherId, Long examId);

    /** 导出成绩为 Excel（.xlsx） */
    void exportExcel(Long teacherId, Long examId, OutputStream out);

    // ================= 学生端 =================

    /** 我的成绩列表（仅已发布） */
    List<StudentGradeVO> listMyGrades(Long studentId);

    /**
     * 我的成绩详情。
     *
     * @return 不可见时返回 null（未发布 / 未交卷 / 非本人）
     */
    PaperGradeDetailVO getMyGradeDetail(Long studentId, Long examId);
}

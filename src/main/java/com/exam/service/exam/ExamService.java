package com.exam.service.exam;

import com.exam.dto.exam.ExamPublishResult;
import com.exam.dto.exam.ExamSaveRequest;
import com.exam.dto.exam.ExamVO;
import com.exam.dto.exam.PaperPreviewVO;
import com.exam.entity.Exam;

import java.util.List;

/**
 * 考试服务（F-60 ~ F-67）。
 * <p>
 * 教师端所有方法必须带 {@code teacherId} 条件；状态与操作的对应关系严格遵循 docs/04 3.3。
 */
public interface ExamService {

    /** 考试列表（按状态筛选，status 为空表示全部） */
    List<ExamVO> listExams(Long teacherId, String status);

    /** 考试详情（含班级名、规则名、统计与各操作可用性） */
    ExamVO getDetail(Long teacherId, Long examId);

    /** 保存考试（草稿）：仅 DRAFT 可编辑；endTime 须大于 startTime；班级与规则须属于本人 */
    ExamVO saveExam(Long teacherId, ExamSaveRequest request);

    /**
     * 发布考试（DRAFT → PUBLISHED），事务内推送考试通知。
     * <p>
     * 班级无学生时允许发布，但提示"当前班级暂无学生"（B-03）。
     */
    ExamPublishResult publishExam(Long teacherId, Long examId);

    /** 撤回（仅 PUBLISHED 且 now < startTime） */
    void withdrawExam(Long teacherId, Long examId);

    /** 提前结束（仅 ONGOING） */
    void endExam(Long teacherId, Long examId);

    /**
     * 抽样预览样卷（不写库）。
     *
     * @param examId 考试 ID，可为 null（此时必须传 ruleId）
     * @param ruleId 规则 ID，可为 null（此时使用考试的规则）
     */
    PaperPreviewVO previewPaper(Long teacherId, Long examId, Long ruleId);

    /** 内部：取本人组织的考试，不存在或越权抛 404 */
    Exam requireOwnedExam(Long teacherId, Long examId);
}

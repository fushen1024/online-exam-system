package com.exam.mapper;

import com.exam.dto.grade.GradeRowVO;
import com.exam.entity.ExamGrade;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 成绩表 Mapper（M5 归属）。表 exam_grade。
 * <p>
 * 写入统一走 {@link #upsert}（{@code INSERT ... ON DUPLICATE KEY UPDATE}，
 * 唯一键 {@code uk_paper}），保证交卷判分、复核、批量批改后的重复汇总幂等。
 */
public interface ExamGradeMapper {

    /** 幂等写入/更新汇总成绩（不改动 created_at） */
    int upsert(ExamGrade grade);

    /** 按试卷查成绩（可能为 null） */
    ExamGrade selectByPaperId(@Param("paperId") Long paperId);

    /** 复核 / 成绩详情用：成绩 + 学号 + 姓名 + 试卷编号 + 考试标题 + 切屏次数 */
    ExamGrade selectDetailByPaperId(@Param("paperId") Long paperId);

    /** 某场考试全部已交卷学生的成绩行（含学号、姓名、切屏次数、未批改主观题数） */
    List<GradeRowVO> selectRowsByExamId(@Param("examId") Long examId);

    /** 学生本人「已发布 + 已交卷」的成绩列表 */
    List<ExamGrade> selectPublishedByStudent(@Param("studentId") Long studentId);

    /** 批量批改失败后标记待人工批改 */
    int updateLlmStatus(@Param("paperId") Long paperId, @Param("llmStatus") String llmStatus);

    /** 汇总分数与复核标志（复核 / 撤销复核后调用） */
    int updateScores(@Param("paperId") Long paperId,
                     @Param("objectiveScore") BigDecimal objectiveScore,
                     @Param("subjectiveScore") BigDecimal subjectiveScore,
                     @Param("totalScore") BigDecimal totalScore,
                     @Param("fullScore") BigDecimal fullScore,
                     @Param("llmStatus") String llmStatus,
                     @Param("teacherReviewed") Integer teacherReviewed);

    /** 成绩统计：份数 / 平均分 / 最高 / 最低 / 及格人数 / 满分 */
    Map<String, Object> selectScoreStat(@Param("examId") Long examId);
}

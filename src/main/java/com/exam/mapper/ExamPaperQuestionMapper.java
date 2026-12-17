package com.exam.mapper;

import com.exam.entity.ExamPaperQuestion;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 试卷题目快照 Mapper（共享核心）。
 * <p>
 * 学生端必须使用 {@link #selectForStudent}，该查询不返回答案类字段。
 */
public interface ExamPaperQuestionMapper {

    int insertBatch(@Param("list") List<ExamPaperQuestion> list);

    ExamPaperQuestion selectById(@Param("id") Long id);

    /** 教师端 / 批改用：完整快照 + 学生作答 */
    List<ExamPaperQuestion> selectByPaperId(@Param("paperId") Long paperId);

    /** 学生端：仅题干、选项、分值、已保存作答（严禁答案类字段） */
    List<ExamPaperQuestion> selectForStudent(@Param("paperId") Long paperId);

    int countByPaperId(@Param("paperId") Long paperId);

    /** 客观题判分：写 is_correct 与 got_score */
    int updateObjectiveGrade(@Param("id") Long id,
                             @Param("isCorrect") Integer isCorrect,
                             @Param("gotScore") BigDecimal gotScore,
                             @Param("gradedAt") LocalDateTime gradedAt);

    /** 大模型批改：只写 ai_score / ai_comment，永不覆盖 */
    int updateAiResult(@Param("id") Long id,
                       @Param("aiScore") BigDecimal aiScore,
                       @Param("aiComment") String aiComment,
                       @Param("gradedAt") LocalDateTime gradedAt);

    /** 大模型批改成功后同步写入 got_score（仅当教师未复核） */
    int updateGotScoreIfNotReviewed(@Param("id") Long id,
                                    @Param("gotScore") BigDecimal gotScore,
                                    @Param("gradedAt") LocalDateTime gradedAt);

    /** 教师复核：写 got_score / teacher_comment / teacher_reviewed */
    int updateTeacherReview(@Param("id") Long id,
                            @Param("gotScore") BigDecimal gotScore,
                            @Param("teacherComment") String teacherComment,
                            @Param("reviewed") Integer reviewed);

    /** 撤销复核 */
    int cancelTeacherReview(@Param("id") Long id);

    /** 批量批改候选：指定试卷集合中未复核的主观题 */
    List<ExamPaperQuestion> selectSubjectiveForBatch(@Param("paperIds") List<Long> paperIds);

    /** 某试卷未批改的主观题数量 */
    int countUngradedSubjective(@Param("paperId") Long paperId);

    /** 成绩统计：各题正确率（按 paper 维度） */
    List<Map<String, Object>> selectQuestionAccuracy(@Param("examId") Long examId);

    /** 错题榜：按题目分组统计错误次数 */
    List<Map<String, Object>> selectWrongRank(@Param("examId") Long examId, @Param("limit") Integer limit);
}

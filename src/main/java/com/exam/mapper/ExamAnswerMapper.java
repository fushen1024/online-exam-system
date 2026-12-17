package com.exam.mapper;

import com.exam.entity.ExamAnswer;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 作答记录 Mapper（M4 归属）。表 exam_answer。
 * <p>
 * 自动保存必须使用 {@link #upsert}，靠 {@code uk_paper_question(paper_id, paper_question_id)}
 * 唯一约束 + {@code INSERT ... ON DUPLICATE KEY UPDATE} 保证幂等，并发保存后写入者生效。
 */
public interface ExamAnswerMapper {

    /**
     * 保存作答（幂等 upsert）。
     * <p>
     * 首次插入 {@code updated_count = 1}；重复保存只更新作答内容并把 {@code updated_count + 1}。
     *
     * @return 影响行数（1 新增 / 2 更新）
     */
    int upsert(ExamAnswer answer);

    /** 某试卷全部作答记录 */
    List<ExamAnswer> selectByPaperId(@Param("paperId") Long paperId);

    /** 单题作答记录，不存在返回 null */
    ExamAnswer selectByPaperQuestion(@Param("paperId") Long paperId,
                                     @Param("paperQuestionId") Long paperQuestionId);

    /** 某试卷已作答题数（客观题有选项或主观题非空即算已答） */
    int countAnswered(@Param("paperId") Long paperId);

    /** 清空某试卷作答（仅调试用，考试流程不调用） */
    int deleteByPaperId(@Param("paperId") Long paperId);
}

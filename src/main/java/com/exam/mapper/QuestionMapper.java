package com.exam.mapper;

import com.exam.entity.Question;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 题目表 Mapper（M2 归属）。
 * <p>
 * 所有查询与变更均带 {@code teacher_id} 条件。
 */
public interface QuestionMapper {

    // ================= 查询 =================

    /** 按筛选条件统计数量（仅 enabled=1） */
    long countByFilter(@Param("teacherId") Long teacherId,
                       @Param("typeId") Long typeId,
                       @Param("difficultyMin") Integer difficultyMin,
                       @Param("difficultyMax") Integer difficultyMax,
                       @Param("knowledgeList") List<String> knowledgeList,
                       @Param("keyword") String keyword);

    /** 按筛选条件分页查询（仅 enabled=1） */
    List<Question> selectByFilter(@Param("teacherId") Long teacherId,
                                  @Param("typeId") Long typeId,
                                  @Param("difficultyMin") Integer difficultyMin,
                                  @Param("difficultyMax") Integer difficultyMax,
                                  @Param("knowledgeList") List<String> knowledgeList,
                                  @Param("keyword") String keyword,
                                  @Param("offset") int offset,
                                  @Param("size") int size);

    /** 按 ID 取题目详情（含题型名与答案形态），必须带 teacher_id 条件 */
    Question selectByIdAndTeacher(@Param("id") Long id, @Param("teacherId") Long teacherId);

    /** 按题干哈希查已有题目（查重用），必须带 teacher_id 条件 */
    Question selectByStemHash(@Param("teacherId") Long teacherId, @Param("stemHash") String stemHash);

    /**
     * 一次性取出本教师全部启用题目的 id 与 stem_hash（导入查重用，避免逐题查询）。
     */
    List<Question> selectIdAndHashAll(@Param("teacherId") Long teacherId);

    /**
     * 批量按题干哈希取题目 ID（批量入库后回查自增主键用），必须带 teacher_id 条件。
     */
    List<Question> selectIdAndHashByStemHashes(@Param("teacherId") Long teacherId,
                                               @Param("stemHashes") List<String> stemHashes);

    /** 导出用：按筛选条件取题目（按题型 sort_order → 题目 id 排序） */
    List<Question> selectForExport(@Param("teacherId") Long teacherId,
                                   @Param("typeIds") List<Long> typeIds,
                                   @Param("questionId") Long questionId,
                                   @Param("difficultyMin") Integer difficultyMin,
                                   @Param("difficultyMax") Integer difficultyMax,
                                   @Param("knowledgeList") List<String> knowledgeList,
                                   @Param("keyword") String keyword);

    // ================= 变更 =================

    /** 新增题目 */
    int insert(Question question);

    /** 批量新增题目（多值 INSERT，每批不超过 500 条），回填自增主键 */
    int batchInsert(@Param("list") List<Question> list);

    /** 编辑题目，必须带 teacher_id 条件 */
    int update(Question question);

    /** 批量软删除（enabled=0），必须带 teacher_id 条件 */
    int softDelete(@Param("ids") List<Long> ids, @Param("teacherId") Long teacherId);
}

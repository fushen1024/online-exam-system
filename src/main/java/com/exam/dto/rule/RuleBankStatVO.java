package com.exam.dto.rule;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 组卷界面题库可用题量统计（F-40）。
 * <p>
 * 数据源为共享只读 {@code QuestionQueryMapper.selectTypeStats(teacherId)}，
 * 前端按 {@code answerForm} 归并为三分类（选择题 / 判断题 / 主观题）展示。
 */
@Data
public class RuleBankStatVO {

    /** 教师题库可用题目总数 */
    private int total;

    /** 各题型明细 */
    private List<TypeStat> types = new ArrayList<>();

    /** 三分类汇总 */
    private GroupStat group = new GroupStat();

    /** 单个题型的可用题量 */
    @Data
    public static class TypeStat {
        private Long typeId;
        private String name;
        private String answerForm;
        private int available;
        /** 是否可自动批改 */
        private boolean objective;
    }

    /** 三分类汇总：选择题（SINGLE+MULTI）/ 判断题 / 主观题 */
    @Data
    public static class GroupStat {
        private int choice;
        private int judge;
        private int subjective;
    }
}

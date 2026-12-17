package com.exam.dto.question;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 各题型可用题量统计（F-40，组卷界面实时显示）。
 * <p>
 * 返回结构严格遵循 docs/03 4.3：
 * <pre>
 * {"total":320,"types":[{"typeId":1,"name":"单选题","answerForm":"SINGLE","available":120,"objective":true}],
 *  "group":{"choice":180,"judge":80,"subjective":60}}
 * </pre>
 */
@Data
public class QuestionStatVO {

    /** 教师题库可用题目总数 */
    private int total;

    /** 各题型明细 */
    private List<TypeStatItem> types = new ArrayList<>();

    /** 三分类汇总 */
    private GroupStat group = new GroupStat();

    /** 单个题型的可用题量 */
    @Data
    public static class TypeStatItem {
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

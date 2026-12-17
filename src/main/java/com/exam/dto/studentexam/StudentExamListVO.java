package com.exam.dto.studentexam;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 学生端「我的考试」三栏列表（F-93）。
 */
@Data
public class StudentExamListVO {

    /** 待参加 */
    private List<StudentExamVO> pending = new ArrayList<>();
    /** 进行中 */
    private List<StudentExamVO> ongoing = new ArrayList<>();
    /** 已结束 */
    private List<StudentExamVO> finished = new ArrayList<>();

    public int getPendingCount() {
        return pending.size();
    }

    public int getOngoingCount() {
        return ongoing.size();
    }

    public int getFinishedCount() {
        return finished.size();
    }
}

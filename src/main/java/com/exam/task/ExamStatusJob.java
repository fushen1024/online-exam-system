package com.exam.task;

import com.exam.mapper.ExamMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 考试状态自动流转任务（docs/04 3.4、docs/03 第 8 章）。
 * <p>
 * 每 1 分钟执行一次：
 * <ul>
 *   <li>PUBLISHED → ONGOING（到达 start_time）</li>
 *   <li>ONGOING → ENDED（到达 end_time）</li>
 *   <li>ENDED → GRADING（自动进入批改）</li>
 * </ul>
 * 每条更新都带状态条件，重复执行无副作用（幂等）。
 * <p>
 * 任务异常必须捕获并记日志，不能让调度线程池因异常中断。
 */
@Component
public class ExamStatusJob {

    private static final Logger log = LoggerFactory.getLogger(ExamStatusJob.class);

    private final ExamMapper examMapper;

    @Autowired
    public ExamStatusJob(ExamMapper examMapper) {
        this.examMapper = examMapper;
    }

    /**
     * 考试状态自动流转：每分钟执行一次（cron 秒位为 0）。
     */
    @Scheduled(cron = "0 * * * * ?")
    public void run() {
        try {
            LocalDateTime now = LocalDateTime.now();
            int toOngoing = examMapper.updatePublishedToOngoing(now);
            int toEnded = examMapper.updateOngoingToEnded(now);
            int toGrading = examMapper.updateEndedToGrading();
            if (toOngoing > 0 || toEnded > 0 || toGrading > 0) {
                log.info("考试状态流转完成：PUBLISHED→ONGOING {} 场，ONGOING→ENDED {} 场，ENDED→GRADING {} 场",
                        toOngoing, toEnded, toGrading);
            }
        } catch (Exception e) {
            // 捕获全部异常，避免调度线程池中断
            log.error("考试状态流转任务执行失败", e);
        }
    }
}

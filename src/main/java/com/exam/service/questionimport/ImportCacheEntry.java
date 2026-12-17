package com.exam.service.questionimport;

import com.exam.dto.question.ImportPendingQuestion;
import com.exam.dto.question.QuestionTypeDto;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 导入预览缓存条目：确认入库所需的全部数据。
 */
@Data
public class ImportCacheEntry {

    /** 所属教师，防止跨教师凭 importId 入库 */
    private Long teacherId;

    /** 过期时间 */
    private LocalDateTime expireAt;

    /** 文件中声明的自定义题型（待创建） */
    private List<QuestionTypeDto> declaredTypes = new ArrayList<>();

    /** 校验通过且不重复、待入库的题目 */
    private List<ImportPendingQuestion> pending = new ArrayList<>();

    /** 因重复被跳过的数量 */
    private int skippedDuplicate;

    public boolean isExpired(LocalDateTime now) {
        return expireAt == null || !expireAt.isAfter(now);
    }
}

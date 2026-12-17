package com.exam.service.questionexport.impl;

import com.exam.common.BizException;
import com.exam.common.JacksonObjectMapperFactory;
import com.exam.dto.question.OptionDto;
import com.exam.dto.question.QuestionBankFile;
import com.exam.dto.question.QuestionDto;
import com.exam.dto.question.QuestionTypeDto;
import com.exam.entity.Question;
import com.exam.entity.QuestionOption;
import com.exam.entity.QuestionType;
import com.exam.mapper.QuestionMapper;
import com.exam.mapper.QuestionQueryMapper;
import com.exam.service.questionexport.QuestionExportService;
import com.exam.service.questiontype.QuestionTypeService;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 题库 JSON 导出服务实现。
 */
@Service
public class QuestionExportServiceImpl implements QuestionExportService {

    private static final Logger log = LoggerFactory.getLogger(QuestionExportServiceImpl.class);

    /** 格式版本 */
    private static final String SCHEMA_VERSION = "1.0";
    /** 导出时间格式：ISO 8601 */
    private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");

    private final QuestionMapper questionMapper;
    private final QuestionQueryMapper questionQueryMapper;
    private final QuestionTypeService questionTypeService;

    @Autowired
    public QuestionExportServiceImpl(QuestionMapper questionMapper,
                                     QuestionQueryMapper questionQueryMapper,
                                     QuestionTypeService questionTypeService) {
        this.questionMapper = questionMapper;
        this.questionQueryMapper = questionQueryMapper;
        this.questionTypeService = questionTypeService;
    }

    @Override
    public QuestionBankFile buildExport(Long teacherId, String exporterName, String typeId, Long questionId,
                                        Integer difficultyMin, Integer difficultyMax,
                                        String knowledge, String keyword) {
        List<Long> typeIds = parseTypeIds(typeId);
        List<String> knowledgeList = splitKnowledge(knowledge);
        String kw = (keyword == null || keyword.isBlank()) ? null : keyword.trim();

        // 排序：question_type.sort_order → question.id（SQL 已保证）
        List<Question> questions = questionMapper.selectForExport(teacherId, typeIds, questionId,
                difficultyMin, difficultyMax, knowledgeList, kw);

        QuestionBankFile file = new QuestionBankFile();
        file.setSchemaVersion(SCHEMA_VERSION);
        file.setExportedAt(OffsetDateTime.now(ZoneOffset.ofHours(8)).format(ISO));
        file.setExportedBy(exporterName);

        // 自定义题型：只导出本次导出题目实际涉及的自定义题型，内置题型不导出
        List<QuestionType> visibleTypes = questionTypeService.listVisibleTypes(teacherId);
        Map<Long, QuestionType> customTypes = new HashMap<>();
        Set<Long> usedTypeIds = new LinkedHashSet<>();
        for (Question q : questions) {
            usedTypeIds.add(q.getTypeId());
        }
        for (QuestionType type : visibleTypes) {
            if (!type.isBuiltin() && usedTypeIds.contains(type.getId())) {
                customTypes.put(type.getId(), type);
            }
        }
        List<QuestionTypeDto> typeDtos = new ArrayList<>(customTypes.size());
        for (QuestionType type : customTypes.values()) {
            QuestionTypeDto dto = new QuestionTypeDto();
            dto.setName(type.getName());
            dto.setAnswerForm(type.getAnswerForm());
            dto.setSortOrder(type.getSortOrder());
            typeDtos.add(dto);
        }
        typeDtos.sort((a, b) -> {
            int sa = a.getSortOrder() == null ? 0 : a.getSortOrder();
            int sb = b.getSortOrder() == null ? 0 : b.getSortOrder();
            return Integer.compare(sa, sb);
        });
        file.setQuestionTypes(typeDtos);

        // 选项：按题目批量取
        Map<Long, List<QuestionOption>> optionMap = new HashMap<>();
        if (!questions.isEmpty()) {
            List<Long> questionIds = questions.stream().map(Question::getId).collect(Collectors.toList());
            for (QuestionOption option : questionQueryMapper.selectOptionsByQuestionIds(questionIds)) {
                optionMap.computeIfAbsent(option.getQuestionId(), k -> new ArrayList<>()).add(option);
            }
        }

        List<QuestionDto> questionDtos = new ArrayList<>(questions.size());
        for (Question q : questions) {
            QuestionDto dto = new QuestionDto();
            dto.setTypeName(q.getTypeName());
            dto.setStem(q.getStem());
            dto.setAnswer(q.getAnswer());
            dto.setReferenceAnswer(q.getReferenceAnswer());
            dto.setRubric(q.getRubric());
            dto.setDifficulty(q.getDifficulty());
            dto.setKnowledge(q.getKnowledge());
            dto.setDefaultScore(q.getDefaultScore());
            dto.setAnalysis(q.getAnalysis());

            List<QuestionOption> options = optionMap.get(q.getId());
            if (options != null && !options.isEmpty()) {
                List<OptionDto> optionDtos = new ArrayList<>(options.size());
                for (QuestionOption option : options) {
                    OptionDto optionDto = new OptionDto();
                    optionDto.setLabel(option.getLabel());
                    optionDto.setContent(option.getContent());
                    optionDtos.add(optionDto);
                }
                dto.setOptions(optionDtos);
            }
            questionDtos.add(dto);
        }
        file.setQuestions(questionDtos);

        log.info("教师导出题库 teacherId={} questions={} customTypes={}",
                teacherId, questionDtos.size(), typeDtos.size());
        return file;
    }

    /** 序列化为 JSON 文本（中文不转义、缩进美化） */
    @Override
    public String toJson(QuestionBankFile file) {
        try {
            return JacksonObjectMapperFactory.shared()
                    .writerWithDefaultPrettyPrinter()
                    .writeValueAsString(file);
        } catch (JsonProcessingException e) {
            throw BizException.badRequest("导出 JSON 失败，请重试");
        }
    }

    // ================= 内部方法 =================

    private List<Long> parseTypeIds(String typeId) {
        if (typeId == null || typeId.isBlank()) {
            return null;
        }
        List<Long> ids = new ArrayList<>();
        for (String part : typeId.split("[,，\\s]+")) {
            String v = part.trim();
            if (v.isEmpty()) {
                continue;
            }
            try {
                ids.add(Long.parseLong(v));
            } catch (NumberFormatException e) {
                throw BizException.badRequest("题型参数格式错误：" + v);
            }
        }
        return ids.isEmpty() ? null : ids;
    }

    private List<String> splitKnowledge(String knowledge) {
        if (knowledge == null || knowledge.isBlank()) {
            return null;
        }
        List<String> list = Arrays.stream(knowledge.split("[,，、;；\\s]+"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .collect(Collectors.toList());
        return list.isEmpty() ? null : list;
    }
}

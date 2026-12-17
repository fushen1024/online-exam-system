package com.exam.service.questionimport.impl;

import com.exam.common.AnswerForm;
import com.exam.common.BizException;
import com.exam.common.Constants;
import com.exam.common.JacksonObjectMapperFactory;
import com.exam.dto.question.ImportDuplicateRow;
import com.exam.dto.question.ImportErrorRow;
import com.exam.dto.question.ImportPendingQuestion;
import com.exam.dto.question.ImportPreviewRow;
import com.exam.dto.question.ImportPreviewVO;
import com.exam.dto.question.ImportResultVO;
import com.exam.dto.question.ImportTypeItem;
import com.exam.dto.question.OptionItem;
import com.exam.dto.question.QuestionTypeDto;
import com.exam.entity.Question;
import com.exam.entity.QuestionOption;
import com.exam.entity.QuestionType;
import com.exam.mapper.QuestionMapper;
import com.exam.mapper.QuestionOptionMapper;
import com.exam.service.question.QuestionDraft;
import com.exam.service.question.QuestionValidator;
import com.exam.service.questionimport.ImportCacheEntry;
import com.exam.service.questionimport.ImportPreviewCache;
import com.exam.service.questionimport.QuestionImportService;
import com.exam.service.questiontype.QuestionTypeService;
import com.exam.util.HashUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * 题库 JSON 导入服务实现（docs/06 第 7、8、11 章）。
 */
@Service
public class QuestionImportServiceImpl implements QuestionImportService {

    private static final Logger log = LoggerFactory.getLogger(QuestionImportServiceImpl.class);

    /** 当前仅支持的格式版本 */
    private static final String SCHEMA_VERSION = "1.0";

    /** 错误清单最多返回条数 */
    private static final int MAX_ERROR_ROWS = 200;
    /** 重复清单最多返回条数 */
    private static final int MAX_DUPLICATE_ROWS = 200;
    /** 预览最多返回条数 */
    private static final int MAX_PREVIEW_ROWS = 20;
    /** 错误信息中题干截断长度 */
    private static final int STEM_SNIPPET_LEN = 30;
    /** 批量插入每批条数 */
    private static final int BATCH_SIZE = 500;

    private static final DateTimeFormatter IMPORT_ID_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final QuestionMapper questionMapper;
    private final QuestionOptionMapper questionOptionMapper;
    private final QuestionTypeService questionTypeService;
    private final ImportPreviewCache previewCache;

    @Autowired
    public QuestionImportServiceImpl(QuestionMapper questionMapper,
                                     QuestionOptionMapper questionOptionMapper,
                                     QuestionTypeService questionTypeService,
                                     ImportPreviewCache previewCache) {
        this.questionMapper = questionMapper;
        this.questionOptionMapper = questionOptionMapper;
        this.questionTypeService = questionTypeService;
        this.previewCache = previewCache;
    }

    private static final class ValidatedImport extends ImportCacheEntry {
        private final Map<String, String> answerForms;

        private ValidatedImport(Map<String, String> answerForms) {
            this.answerForms = Map.copyOf(answerForms);
        }
    }

    // ================= 阶段一：解析与预览 =================

    @Override
    public ImportPreviewVO preview(Long teacherId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw BizException.badRequest("请选择要导入的 JSON 文件");
        }
        if (file.getSize() > Constants.IMPORT_MAX_BYTES) {
            throw BizException.badRequest("文件过大，最大支持 20MB");
        }

        String text = readUtf8(file);
        JsonNode root = parseJson(text);

        // ---- 整体校验（直接返回错误，不进入逐题校验） ----
        JsonNode versionNode = root.get("schemaVersion");
        if (versionNode == null || versionNode.isNull()) {
            throw BizException.badRequest("缺少 schemaVersion 字段");
        }
        String version = versionNode.asText();
        if (!SCHEMA_VERSION.equals(version)) {
            throw BizException.badRequest("不支持的格式版本 " + version + "，当前仅支持 " + SCHEMA_VERSION);
        }
        if (!root.has("questions")) {
            throw BizException.badRequest("缺少 questions 字段");
        }
        JsonNode questionsNode = root.get("questions");
        if (!questionsNode.isArray()) {
            throw BizException.badRequest("questions 必须是数组");
        }

        // ---- 题型声明 ----
        List<QuestionTypeDto> declaredTypes = parseDeclaredTypes(root.get("questionTypes"));

        // ---- 已有题型索引（内置 + 本人自定义，含已停用） ----
        Map<String, QuestionType> existingTypes = new HashMap<>();
        for (QuestionType type : questionTypeService.listVisibleTypes(teacherId)) {
            existingTypes.put(type.getName(), type);
        }

        // ---- 查重：一次性取出本教师全部 stem_hash ----
        Map<String, Long> hashToQuestionId = new HashMap<>();
        for (Question q : questionMapper.selectIdAndHashAll(teacherId)) {
            hashToQuestionId.putIfAbsent(q.getStemHash(), q.getId());
        }
        Set<String> fileHashes = new HashSet<>();

        ImportPreviewVO report = new ImportPreviewVO();
        List<ImportErrorRow> errors = new ArrayList<>();
        List<ImportDuplicateRow> duplicates = new ArrayList<>();
        List<ImportPendingQuestion> pending = new ArrayList<>();
        Map<String, int[]> typeCounter = new LinkedHashMap<>();
        Map<String, String> answerForms = new HashMap<>();
        int errorCount = 0;
        int duplicateCount = 0;

        int total = questionsNode.size();
        for (int i = 0; i < total; i++) {
            int row = i + 1;
            JsonNode node = questionsNode.get(i);
            if (node == null || !node.isObject()) {
                errors.add(ImportErrorRow.of(row, "questions", "题目必须是 JSON 对象", null));
                errorCount++;
                continue;
            }

            String typeName = textOf(node, "typeName");
            String stem = textOf(node, "stem");
            String stemSnippet = snippet(stem);

            if (typeName == null || typeName.isBlank()) {
                errors.add(ImportErrorRow.of(row, "typeName", "缺少题型 typeName", stemSnippet));
                errorCount++;
                continue;
            }
            typeName = typeName.trim();

            // 解析答案形态：优先已有题型，其次 questionTypes 声明
            QuestionType existing = existingTypes.get(typeName);
            QuestionTypeDto declared = findDeclared(declaredTypes, typeName);
            String answerForm;
            if (existing != null) {
                if (!existing.isActive()) {
                    errors.add(ImportErrorRow.of(row, "typeName", "该题型已停用，无法导入", stemSnippet));
                    errorCount++;
                    continue;
                }
                answerForm = existing.getAnswerForm();
            } else if (declared != null) {
                answerForm = declared.getAnswerForm();
            } else {
                errors.add(ImportErrorRow.of(row, "typeName",
                        "未知题型 \"" + typeName + "\"，请先在 questionTypes 中声明", stemSnippet));
                errorCount++;
                continue;
            }

            // ---- 逐题校验（收集全部错误） ----
            QuestionDraft draft = toDraft(node, answerForm);
            QuestionValidator.Result result = QuestionValidator.validate(draft);
            if (!result.isValid()) {
                for (QuestionValidator.Issue issue : result.getIssues()) {
                    errors.add(ImportErrorRow.of(row, issue.getField(), issue.getReason(), stemSnippet));
                }
                errorCount++;
                continue;
            }

            // ---- 查重 ----
            String normalizedStem = draft.getStem().trim();
            String stemHash = HashUtil.stemHash(normalizedStem);
            Long existingId = hashToQuestionId.get(stemHash);
            if (existingId != null) {
                duplicates.add(ImportDuplicateRow.of(row, normalizedStem, existingId, "EXISTING"));
                duplicateCount++;
                continue;
            }
            if (!fileHashes.add(stemHash)) {
                duplicates.add(ImportDuplicateRow.of(row, normalizedStem, null, "FILE"));
                duplicateCount++;
                continue;
            }

            ImportPendingQuestion item = new ImportPendingQuestion();
            item.setRow(row);
            item.setTypeName(typeName);
            item.setStem(normalizedStem);
            item.setStemHash(stemHash);
            item.setAnswer(result.getNormalizedAnswer());
            item.setReferenceAnswer(trimToNull(draft.getReferenceAnswer()));
            item.setRubric(trimToNull(draft.getRubric()));
            item.setAnalysis(trimToNull(draft.getAnalysis()));
            item.setDifficulty(result.getDifficulty());
            item.setKnowledge(trimToNull(draft.getKnowledge()));
            item.setDefaultScore(result.getDefaultScore());
            item.setOptions(result.getNormalizedOptions());
            pending.add(item);
            answerForms.put(typeName, answerForm);

            typeCounter.merge(typeName, new int[]{1}, (old, cur) -> new int[]{old[0] + 1});
        }

        // ---- 组装报告 ----
        report.setTotal(total);
        report.setValid(pending.size());
        report.setDuplicate(duplicateCount);
        report.setInvalid(errorCount);

        report.setErrorsTruncated(errors.size() > MAX_ERROR_ROWS);
        report.setDuplicatesTruncated(duplicates.size() > MAX_DUPLICATE_ROWS);
        report.setErrors(errors.size() > MAX_ERROR_ROWS ? new ArrayList<>(errors.subList(0, MAX_ERROR_ROWS)) : errors);
        report.setDuplicates(duplicates.size() > MAX_DUPLICATE_ROWS
                ? new ArrayList<>(duplicates.subList(0, MAX_DUPLICATE_ROWS)) : duplicates);

        for (Map.Entry<String, int[]> entry : typeCounter.entrySet()) {
            String typeName = entry.getKey();
            QuestionType existing = existingTypes.get(typeName);
            boolean exists = existing != null;
            String answerForm = exists ? existing.getAnswerForm() : findDeclared(declaredTypes, typeName).getAnswerForm();
            report.getTypes().add(ImportTypeItem.of(typeName, entry.getValue()[0], exists, !exists, answerForm));
        }

        for (int i = 0; i < Math.min(pending.size(), MAX_PREVIEW_ROWS); i++) {
            ImportPendingQuestion item = pending.get(i);
            report.getPreview().add(ImportPreviewRow.of(item.getRow(), item.getTypeName(), item.getStem(),
                    item.getAnswer(), item.getDifficulty(), item.getOptions().size()));
        }

        report.setSummary(buildSummary(total, pending.size(), errorCount, duplicateCount));

        // ---- 写入预览缓存 ----
        ImportCacheEntry cacheEntry = new ValidatedImport(answerForms);
        cacheEntry.setTeacherId(teacherId);
        cacheEntry.setDeclaredTypes(declaredTypes);
        cacheEntry.setPending(pending);
        cacheEntry.setSkippedDuplicate(duplicateCount);

        String importId = generateImportId();
        LocalDateTime expireAt = previewCache.put(importId, cacheEntry);
        report.setImportId(importId);
        report.setExpireAt(expireAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")));

        log.info("题库导入预览 teacherId={} importId={} total={} valid={} duplicate={} invalid={}",
                teacherId, importId, total, pending.size(), duplicateCount, errorCount);
        return report;
    }

    // ================= 阶段二：确认入库 =================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ImportResultVO confirm(Long teacherId, String importId) {
        if (importId == null || importId.isBlank()) {
            throw BizException.badRequest("缺少 importId 参数");
        }
        ImportCacheEntry entry = previewCache.get(importId);
        if (!(entry instanceof ValidatedImport validated)) {
            throw BizException.notFound("导入会话不存在或已过期，请重新上传文件");
        }
        if (!entry.getTeacherId().equals(teacherId)) {
            throw BizException.forbidden("无权确认该导入会话");
        }
        if (entry.getPending().isEmpty()) {
            previewCache.remove(importId);
            throw BizException.badRequest("没有可导入的题目，请修正文件后重新上传");
        }

        List<ImportPendingQuestion> pending = entry.getPending();
        if (!queryIdsByHashes(teacherId, pending).isEmpty()) {
            throw BizException.conflict("预览后题库新增了相同题干，请重新上传文件并预览");
        }

        ImportResultVO result = new ImportResultVO();

        // ---- 题型匹配 / 自动创建 ----
        Map<String, Long> typeIdMap = new HashMap<>();
        for (ImportPendingQuestion item : entry.getPending()) {
            String typeName = item.getTypeName();
            if (typeIdMap.containsKey(typeName)) {
                continue;
            }
            QuestionType type = questionTypeService.findByName(teacherId, typeName);
            if (type == null) {
                QuestionTypeDto declared = findDeclared(entry.getDeclaredTypes(), typeName);
                if (declared == null) {
                    throw BizException.badRequest("未知题型 \"" + typeName + "\"，请重新上传文件");
                }
                type = questionTypeService.createInternal(teacherId, typeName,
                        declared.getAnswerForm(), declared.getSortOrder());
                result.getCreatedTypes().add(typeName);
            }
            if (!type.isActive()) {
                throw BizException.badRequest("题型「" + typeName + "」已停用，无法导入");
            }
            if (!Objects.equals(validated.answerForms.get(typeName), type.getAnswerForm())) {
                throw BizException.conflict("题型「" + typeName + "」的答题形态已变更，请重新预览");
            }
            typeIdMap.put(typeName, type.getId());
        }

        // ---- 批量入库（每批 500 条） ----
        List<Question> batch = new ArrayList<>(BATCH_SIZE);
        for (ImportPendingQuestion item : pending) {
            Question question = new Question();
            question.setTypeId(typeIdMap.get(item.getTypeName()));
            question.setTeacherId(teacherId);
            question.setStem(item.getStem());
            question.setStemHash(item.getStemHash());
            question.setAnswer(item.getAnswer());
            question.setReferenceAnswer(item.getReferenceAnswer());
            question.setRubric(item.getRubric());
            question.setAnalysis(item.getAnalysis());
            question.setDifficulty(item.getDifficulty());
            question.setKnowledge(item.getKnowledge());
            question.setDefaultScore(item.getDefaultScore());
            question.setEnabled(1);
            batch.add(question);

            if (batch.size() >= BATCH_SIZE) {
                questionMapper.batchInsert(batch);
                batch.clear();
            }
        }
        if (!batch.isEmpty()) {
            questionMapper.batchInsert(batch);
        }

        // ---- 回查自增主键并批量写入选项 ----
        Map<String, Long> hashToId = queryIdsByHashes(teacherId, pending);
        List<QuestionOption> optionBatch = new ArrayList<>();
        for (ImportPendingQuestion item : pending) {
            Long questionId = hashToId.get(item.getStemHash());
            if (questionId == null) {
                throw BizException.conflict("题目入库失败：无法定位题干「" + snippet(item.getStem()) + "」");
            }
            List<OptionItem> options = item.getOptions();
            for (int i = 0; i < options.size(); i++) {
                OptionItem optionItem = options.get(i);
                QuestionOption option = new QuestionOption();
                option.setQuestionId(questionId);
                option.setLabel(optionItem.getLabel());
                option.setContent(optionItem.getContent());
                option.setIsCorrect(optionItem.getIsCorrect() == null ? 0 : optionItem.getIsCorrect());
                option.setSortOrder(i + 1);
                optionBatch.add(option);

                if (optionBatch.size() >= BATCH_SIZE) {
                    questionOptionMapper.batchInsert(optionBatch);
                    optionBatch.clear();
                }
            }
        }
        if (!optionBatch.isEmpty()) {
            questionOptionMapper.batchInsert(optionBatch);
        }

        result.setInserted(pending.size());
        result.setSkippedDuplicate(entry.getSkippedDuplicate());

        // 确认入库后立即移除缓存
        previewCache.remove(importId);

        log.info("题库导入确认入库 teacherId={} importId={} inserted={} skippedDuplicate={} createdTypes={}",
                teacherId, importId, result.getInserted(), result.getSkippedDuplicate(), result.getCreatedTypes());
        return result;
    }

    @Override
    public int cleanExpiredCache() {
        return previewCache.cleanExpired();
    }

    // ================= 解析辅助 =================

    /** 严格按 UTF-8 解码，失败则报「文件编码必须为 UTF-8」 */
    private String readUtf8(MultipartFile file) {
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw BizException.badRequest("读取上传文件失败，请重试");
        }
        if (bytes.length > Constants.IMPORT_MAX_BYTES) {
            throw BizException.badRequest("文件过大，最大支持 20MB");
        }
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException e) {
            throw BizException.badRequest("文件编码必须为 UTF-8");
        }
        // 去除 UTF-8 BOM
        if (!text.isEmpty() && text.charAt(0) == '\uFEFF') {
            text = text.substring(1);
        }
        return text;
    }

    private JsonNode parseJson(String text) {
        ObjectMapper mapper = JacksonObjectMapperFactory.shared();
        try {
            JsonNode root = mapper.readTree(text);
            if (root == null || !root.isObject()) {
                throw BizException.badRequest("文件不是合法的 JSON 格式：顶层必须是对象");
            }
            return root;
        } catch (JsonProcessingException e) {
            String location = e.getLocation() == null ? ""
                    : "（第 " + e.getLocation().getLineNr() + " 行第 " + e.getLocation().getColumnNr() + " 列）";
            throw BizException.badRequest("文件不是合法的 JSON 格式" + location + "：" + e.getOriginalMessage());
        }
    }

    private List<QuestionTypeDto> parseDeclaredTypes(JsonNode node) {
        List<QuestionTypeDto> list = new ArrayList<>();
        if (node == null || node.isNull()) {
            return list;
        }
        if (!node.isArray()) {
            throw BizException.badRequest("questionTypes 必须是数组");
        }
        for (JsonNode item : node) {
            if (item == null || !item.isObject()) {
                throw BizException.badRequest("questionTypes 中的题型必须是对象");
            }
            String name = textOf(item, "name");
            String answerForm = textOf(item, "answerForm");
            if (name == null || name.isBlank()) {
                throw BizException.badRequest("questionTypes 中存在缺少 name 的题型");
            }
            name = name.trim();
            if (name.length() < 2 || name.length() > 50) {
                throw BizException.badRequest("题型名称 \"" + name + "\" 必须为 2–50 位");
            }
            answerForm = answerForm == null ? null : answerForm.trim().toUpperCase();
            if (!AnswerForm.isValid(answerForm)) {
                throw BizException.badRequest("题型 \"" + name + "\" 的 answerForm 必须为 SINGLE / MULTI / JUDGE / TEXT 之一");
            }
            QuestionTypeDto dto = new QuestionTypeDto();
            dto.setName(name);
            dto.setAnswerForm(answerForm);
            JsonNode sortOrderNode = item.get("sortOrder");
            dto.setSortOrder(sortOrderNode == null || !sortOrderNode.canConvertToInt()
                    ? 0 : sortOrderNode.asInt());
            list.add(dto);
        }
        return list;
    }

    private QuestionTypeDto findDeclared(List<QuestionTypeDto> declared, String typeName) {
        for (QuestionTypeDto dto : declared) {
            if (dto.getName().equals(typeName)) {
                return dto;
            }
        }
        return null;
    }

    /** 把 JSON 节点转换为校验用的草稿，保留「字段是否出现」信息 */
    private QuestionDraft toDraft(JsonNode node, String answerForm) {
        QuestionDraft draft = new QuestionDraft();
        draft.setAnswerForm(answerForm);
        draft.setStem(textOf(node, "stem"));
        draft.setAnalysis(textOf(node, "analysis"));
        draft.setKnowledge(textOf(node, "knowledge"));
        draft.setReferenceAnswer(textOf(node, "referenceAnswer"));
        draft.setRubric(textOf(node, "rubric"));

        JsonNode optionsNode = node.get("options");
        draft.setOptionsPresent(optionsNode != null && !optionsNode.isNull());
        if (optionsNode != null && optionsNode.isArray()) {
            List<OptionItem> options = new ArrayList<>();
            for (JsonNode optionNode : optionsNode) {
                OptionItem item = new OptionItem();
                if (optionNode != null && optionNode.isObject()) {
                    item.setLabel(textOf(optionNode, "label"));
                    item.setContent(textOf(optionNode, "content"));
                }
                options.add(item);
            }
            draft.setOptions(options);
        }

        JsonNode answerNode = node.get("answer");
        draft.setAnswerPresent(answerNode != null && !answerNode.isNull());
        draft.setAnswer(textOf(node, "answer"));

        JsonNode difficultyNode = node.get("difficulty");
        draft.setDifficultyPresent(difficultyNode != null && !difficultyNode.isNull());
        if (difficultyNode != null && !difficultyNode.isNull()) {
            draft.setDifficulty(difficultyNode.isIntegralNumber() && difficultyNode.canConvertToInt()
                    ? difficultyNode.intValue() : null);
        }

        JsonNode scoreNode = node.get("defaultScore");
        draft.setDefaultScorePresent(scoreNode != null && !scoreNode.isNull());
        if (scoreNode != null && !scoreNode.isNull()) {
            try {
                draft.setDefaultScore(scoreNode.isNumber()
                        ? scoreNode.decimalValue() : new BigDecimal(scoreNode.asText().trim()));
            } catch (NumberFormatException e) {
                draft.setDefaultScore(null);
            }
        }
        return draft;
    }

    private String textOf(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        return value.isTextual() ? value.asText() : value.toString();
    }

    private Map<String, Long> queryIdsByHashes(Long teacherId, List<ImportPendingQuestion> pending) {
        Map<String, Long> map = new HashMap<>();
        List<String> hashes = new ArrayList<>(pending.size());
        for (ImportPendingQuestion item : pending) {
            hashes.add(item.getStemHash());
        }
        for (int start = 0; start < hashes.size(); start += BATCH_SIZE) {
            List<String> chunk = hashes.subList(start, Math.min(start + BATCH_SIZE, hashes.size()));
            for (Question q : questionMapper.selectIdAndHashByStemHashes(teacherId, chunk)) {
                map.putIfAbsent(q.getStemHash(), q.getId());
            }
        }
        return map;
    }

    private String generateImportId() {
        return "imp_" + LocalDateTime.now().format(IMPORT_ID_DATE) + "_"
                + UUID.randomUUID().toString().replace("-", "").substring(0, 6);
    }

    private String buildSummary(int total, int valid, int invalid, int duplicate) {
        if (invalid == 0 && duplicate == 0) {
            return "共 " + total + " 题，全部校验通过";
        }
        if (invalid == 0) {
            return "共 " + total + " 题，" + valid + " 题可导入，"
                    + duplicate + " 题与已有题目重复将被跳过";
        }
        return "共 " + total + " 题，" + valid + " 题可导入，"
                + invalid + " 题校验失败，" + duplicate + " 题重复";
    }

    private String snippet(String stem) {
        if (stem == null) {
            return null;
        }
        String v = stem.trim();
        return v.length() > STEM_SNIPPET_LEN ? v.substring(0, STEM_SNIPPET_LEN) : v;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim();
        return v.isEmpty() ? null : v;
    }
}

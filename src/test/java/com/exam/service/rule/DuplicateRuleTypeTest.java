package com.exam.service.rule;

import com.exam.common.BizException;
import com.exam.dto.rule.RuleItemRequest;
import com.exam.dto.rule.RuleSaveRequest;
import com.exam.entity.PaperRule;
import com.exam.entity.PaperRuleItem;
import com.exam.entity.QuestionType;
import com.exam.mapper.QuestionQueryMapper;
import com.exam.service.paper.impl.PaperGenerateServiceImpl;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class DuplicateRuleTypeTest {
    @Test
    void rejectsRepeatedTypeEvenWithDifferentFilters() {
        RuleItemRequest a = item(1L);
        RuleItemRequest b = item(1L);
        b.setDifficultyMin(2);
        assertFalse(validator().validate(3L, rule(a, b)).isValid());
    }

    @Test
    void acceptsDistinctTypes() {
        assertTrue(validator().validate(3L, rule(item(1L), item(2L))).isValid());
    }

    @Test
    void rejectsLegacyDuplicateBeforeQueryingQuestions() {
        PaperRuleItem a = new PaperRuleItem();
        a.setTypeId(1L);
        a.setQuestionCount(1);
        PaperRuleItem b = new PaperRuleItem();
        b.setTypeId(1L);
        b.setQuestionCount(1);
        PaperRuleService rules = stub(PaperRuleService.class, (name, args) -> {
            if (name.equals("requireOwnedRule")) {
                PaperRule rule = new PaperRule();
                rule.setId(8L);
                return rule;
            }
            if (name.equals("listItems")) return List.of(a, b);
            throw new AssertionError(name);
        });
        QuestionQueryMapper bank = stub(QuestionQueryMapper.class, (name, args) -> {
            throw new AssertionError("Question lookup with invalid rule: " + name);
        });
        PaperGenerateServiceImpl service = new PaperGenerateServiceImpl(null, null, null, bank, rules);
        assertThrows(BizException.class, () -> service.previewByRule(8L, 3L));
    }

    private static RuleValidator validator() {
        return new RuleValidator(stub(QuestionQueryMapper.class, (name, args) -> {
            if (name.equals("countAvailable")) return 5;
            if (name.equals("selectTypeById")) {
                QuestionType type = new QuestionType();
                type.setName("Sample");
                return type;
            }
            throw new AssertionError(name);
        }));
    }

    private static RuleSaveRequest rule(RuleItemRequest... items) {
        RuleSaveRequest r = new RuleSaveRequest();
        r.setName("Sample rule");
        r.setTotalScore(BigDecimal.valueOf(items.length));
        r.setSuggestDuration(30);
        r.setItems(List.of(items));
        return r;
    }

    private static RuleItemRequest item(long id) {
        RuleItemRequest item = new RuleItemRequest();
        item.setTypeId(id);
        item.setQuestionCount(1);
        item.setScorePerQuestion(BigDecimal.ONE);
        return item;
    }

    @FunctionalInterface
    interface Reply { Object get(String method, Object[] args); }

    private static <T> T stub(Class<T> type, Reply reply) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) -> reply.get(method.getName(), args)));
    }
}


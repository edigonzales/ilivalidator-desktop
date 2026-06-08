package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.ilivalidatordesktop.validation.groovy.api.RulePredicate;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleDefinition;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleId;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSeverity;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSource;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.TargetClass;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RuleSetTest {

    private static RuleDefinition makeRule(String id, String target, String message) {
        RuleId ruleId = new RuleId(id);
        RuleSource source = RuleSource.unknown(Path.of("test.groovy"));
        RulePredicate check = (self, ctx) -> true;

        return new RuleDefinition() {
            @Override public RuleId id() { return ruleId; }
            @Override public String message() { return message; }
            @Override public RuleSeverity severity() { return RuleSeverity.ERROR; }
            @Override public List<TargetClass> targets() { return List.of(TargetClass.of(target)); }
            @Override public java.util.Optional<RulePredicate> where() { return java.util.Optional.empty(); }
            @Override public RulePredicate check() { return check; }
            @Override public RuleSource source() { return source; }
            @Override public java.util.Map<String, Object> metadata() { return java.util.Map.of(); }
        };
    }

    @Test
    void validRuleSet() {
        RuleSet ruleSet = new RuleSet(
            List.of(makeRule("rule-1", "Model.ClassA", "Msg A"),
                     makeRule("rule-2", "Model.ClassB", "Msg B")),
            List.of(Path.of("test.groovy"))
        );
        assertEquals(2, ruleSet.size());
        assertFalse(ruleSet.isEmpty());
    }

    @Test
    void emptyRuleSet() {
        RuleSet ruleSet = new RuleSet(List.of(), List.of());
        assertTrue(ruleSet.isEmpty());
        assertEquals(0, ruleSet.size());
    }

    @Test
    void duplicateIdsAreRejected() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
            new RuleSet(
                List.of(makeRule("same-id", "Model.A", "Msg A"),
                         makeRule("same-id", "Model.B", "Msg B")),
                List.of(Path.of("test.groovy"))
            )
        );
        assertTrue(ex.getMessage().contains("Duplicate"));
        assertTrue(ex.getMessage().contains("same-id"));
    }

    @Test
    void rulesAreUnmodifiable() {
        RuleSet ruleSet = new RuleSet(
            List.of(makeRule("rule-1", "Model.ClassA", "Msg")),
            List.of(Path.of("test.groovy"))
        );
        assertThrows(UnsupportedOperationException.class, () ->
            ruleSet.rules().add(makeRule("rule-2", "Model.B", "Msg B")));
    }

    @Test
    void contentHashIsDeterministic() {
        RuleSet r1 = new RuleSet(
            List.of(makeRule("rule-1", "Model.ClassA", "Msg")),
            List.of()
        );
        RuleSet r2 = new RuleSet(
            List.of(makeRule("rule-1", "Model.ClassA", "Msg")),
            List.of()
        );
        assertEquals(r1.contentHash(), r2.contentHash());
    }

    @Test
    void contentHashDiffersForDifferentRules() {
        RuleSet r1 = new RuleSet(
            List.of(makeRule("rule-1", "Model.ClassA", "Msg A")),
            List.of()
        );
        RuleSet r2 = new RuleSet(
            List.of(makeRule("rule-2", "Model.ClassB", "Msg B")),
            List.of()
        );
        assertNotEquals(r1.contentHash(), r2.contentHash());
    }
}

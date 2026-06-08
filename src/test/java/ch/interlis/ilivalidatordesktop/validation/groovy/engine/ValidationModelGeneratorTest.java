package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleDefinition;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleId;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSeverity;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSource;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.TargetClass;
import ch.interlis.ilivalidatordesktop.validation.groovy.api.RulePredicate;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ValidationModelGeneratorTest {

    private final ValidationModelGenerator generator = new ValidationModelGenerator();

    private static RuleDefinition makeRule(
        String id, String message, RuleSeverity severity,
        List<String> targets, RulePredicate check
    ) {
        return makeRule(id, message, severity, targets, check, null);
    }

    private static RuleDefinition makeRule(
        String id, String message, RuleSeverity severity,
        List<String> targets, RulePredicate check,
        RulePredicate where
    ) {
        RuleId ruleId = new RuleId(id);
        RuleSource source = RuleSource.unknown(Path.of("test.groovy"));

        return new RuleDefinition() {
            @Override public RuleId id() { return ruleId; }
            @Override public String message() { return message; }
            @Override public RuleSeverity severity() { return severity; }
            @Override public List<TargetClass> targets() {
                return targets.stream().map(TargetClass::of).toList();
            }
            @Override public java.util.Optional<RulePredicate> where() {
                return java.util.Optional.ofNullable(where);
            }
            @Override public RulePredicate check() { return check; }
            @Override public RuleSource source() { return source; }
            @Override public java.util.Map<String, Object> metadata() {
                return java.util.Map.of();
            }
        };
    }

    private static final RulePredicate ALWAYS_TRUE = (self, ctx) -> true;

    @Test
    void singleRuleSingleClass() {
        RuleSet ruleSet = new RuleSet(
            List.of(makeRule("title-present", "The title is required.",
                RuleSeverity.ERROR, List.of("Example.Topic.Dataset"), ALWAYS_TRUE)),
            List.of(Path.of("test.groovy"))
        );

        GeneratedModelResult result = generator.generate(ruleSet);

        assertTrue(result.modelName().startsWith("GeneratedGroovyValidation_"));
        assertEquals(8, result.modelName().substring("GeneratedGroovyValidation_".length()).length());

        String ili = result.iliContent();
        assertTrue(ili.contains("INTERLIS 2.4;"));
        assertTrue(ili.contains("CONTRACTED MODEL " + result.modelName()));
        assertTrue(ili.contains("IMPORTS"));
        assertTrue(ili.contains("Example"));
        assertTrue(ili.contains("GroovyValidationRuntime"));

        assertTrue(ili.contains("VIEW TOPIC TopicChecks"));
        assertTrue(ili.contains("DEPENDS ON Example.Topic"));
        assertTrue(ili.contains("VIEW Rule_title_present_Dataset"));
        assertTrue(ili.contains("PROJECTION OF Example.Topic.Dataset"));
        assertTrue(ili.contains("ALL OF Dataset"));
        assertTrue(ili.contains("!!@ name = title-present"));
        assertTrue(ili.contains("!!@ ilivalid.msg = \"The title is required.\""));
        assertTrue(ili.contains("MANDATORY CONSTRAINT"));
        assertTrue(ili.contains("GroovyValidationRuntime.check(\"title-present\")"));

        assertTrue(ili.contains("END " + result.modelName()));
        assertFalse(result.hasWarnings());

        long countEndView = ili.lines()
            .filter(l -> l.contains("END Rule_"))
            .count();
        assertEquals(1, countEndView);
    }

    @Test
    void twoRulesOnSameClass() {
        RuleSet ruleSet = new RuleSet(
            List.of(
                makeRule("title-present", "Title required.",
                    RuleSeverity.ERROR, List.of("Example.Topic.Dataset"), ALWAYS_TRUE),
                makeRule("description-present", "Description required.",
                    RuleSeverity.ERROR, List.of("Example.Topic.Dataset"), ALWAYS_TRUE)
            ),
            List.of(Path.of("test.groovy"))
        );

        GeneratedModelResult result = generator.generate(ruleSet);
        String ili = result.iliContent();

        assertTrue(ili.contains("VIEW Rule_title_present_Dataset"));
        assertTrue(ili.contains("VIEW Rule_description_present_Dataset"));
        assertTrue(ili.contains("GroovyValidationRuntime.check(\"title-present\")"));
        assertTrue(ili.contains("GroovyValidationRuntime.check(\"description-present\")"));

        long countMandatory = ili.lines()
            .filter(l -> l.trim().startsWith("MANDATORY CONSTRAINT"))
            .count();
        assertEquals(2, countMandatory);
    }

    @Test
    void multipleTargetClasses() {
        RuleSet ruleSet = new RuleSet(
            List.of(makeRule("identifier-present", "Identifier required.",
                RuleSeverity.ERROR,
                List.of("Catalog.Topic.Dataset", "Catalog.Topic.DatasetSeries"),
                ALWAYS_TRUE)),
            List.of(Path.of("test.groovy"))
        );

        GeneratedModelResult result = generator.generate(ruleSet);
        String ili = result.iliContent();

        assertTrue(ili.contains("PROJECTION OF Catalog.Topic.Dataset"));
        assertTrue(ili.contains("PROJECTION OF Catalog.Topic.DatasetSeries"));
        assertTrue(ili.contains("IMPORTS"));
        assertTrue(ili.contains("Catalog"));

        long countProjections = ili.lines()
            .filter(l -> l.contains("PROJECTION OF"))
            .count();
        assertEquals(2, countProjections);
    }

    @Test
    void warningSeverityUsesConstraint() {
        RuleSet ruleSet = new RuleSet(
            List.of(makeRule("recommended-field", "Recommended to set.",
                RuleSeverity.WARNING, List.of("Example.Topic.Dataset"), ALWAYS_TRUE)),
            List.of(Path.of("test.groovy"))
        );

        GeneratedModelResult result = generator.generate(ruleSet);
        String ili = result.iliContent();

        assertTrue(ili.contains("      CONSTRAINT"));
        assertFalse(ili.contains("      MANDATORY CONSTRAINT"));
    }

    @Test
    void deterministicModelName() {
        RuleSet r1 = new RuleSet(
            List.of(makeRule("rule-1", "Message",
                RuleSeverity.ERROR, List.of("Example.Topic.Dataset"), ALWAYS_TRUE)),
            List.of(Path.of("test.groovy"))
        );
        RuleSet r2 = new RuleSet(
            List.of(makeRule("rule-1", "Message",
                RuleSeverity.ERROR, List.of("Example.Topic.Dataset"), ALWAYS_TRUE)),
            List.of(Path.of("test.groovy"))
        );

        GeneratedModelResult result1 = generator.generate(r1);
        GeneratedModelResult result2 = generator.generate(r2);

        assertEquals(result1.modelName(), result2.modelName());
        assertEquals(result1.contentHash(), result2.contentHash());
    }

    @Test
    void differentRuleSetsGiveDifferentHashes() {
        RuleSet r1 = new RuleSet(
            List.of(makeRule("rule-1", "Message A",
                RuleSeverity.ERROR, List.of("Example.Topic.Dataset"), ALWAYS_TRUE)),
            List.of(Path.of("test.groovy"))
        );
        RuleSet r2 = new RuleSet(
            List.of(makeRule("rule-2", "Message B",
                RuleSeverity.ERROR, List.of("Example.Topic.Dataset"), ALWAYS_TRUE)),
            List.of(Path.of("test.groovy"))
        );

        GeneratedModelResult result1 = generator.generate(r1);
        GeneratedModelResult result2 = generator.generate(r2);

        assertNotEquals(result1.modelName(), result2.modelName());
        assertNotEquals(result1.contentHash(), result2.contentHash());
    }

    @Test
    void metaAttributesPresent() {
        RuleSet ruleSet = new RuleSet(
            List.of(makeRule("my-rule-1", "Some error message with \"quotes\".",
                RuleSeverity.ERROR, List.of("Example.Topic.Dataset"), ALWAYS_TRUE)),
            List.of(Path.of("test.groovy"))
        );

        GeneratedModelResult result = generator.generate(ruleSet);
        String ili = result.iliContent();

        assertTrue(ili.contains("!!@ name = my-rule-1"));
        assertTrue(ili.contains("!!@ ilivalid.msg = \"Some error message with \\\"quotes\\\".\""));
    }

    @Test
    void emptyRuleSetThrows() {
        assertThrows(IllegalArgumentException.class, () ->
            generator.generate(new RuleSet(List.of(), List.of()))
        );
    }

    @Test
    void nameWithDashesIsMangled() {
        RuleSet ruleSet = new RuleSet(
            List.of(makeRule("check-id-unique", "Must be unique.",
                RuleSeverity.ERROR, List.of("Example.Topic.Dataset"), ALWAYS_TRUE)),
            List.of(Path.of("test.groovy"))
        );

        GeneratedModelResult result = generator.generate(ruleSet);
        String ili = result.iliContent();

        assertTrue(ili.contains("VIEW Rule_check_id_unique_Dataset"));
        assertTrue(ili.contains("GroovyValidationRuntime.check(\"check-id-unique\")"));
    }

    @Test
    void importsAreSorted() {
        RuleSet ruleSet = new RuleSet(
            List.of(
                makeRule("a", "A", RuleSeverity.ERROR,
                    List.of("ZModel.ZTopic.ZClass"), ALWAYS_TRUE),
                makeRule("b", "B", RuleSeverity.ERROR,
                    List.of("AModel.ATopic.AClass"), ALWAYS_TRUE)
            ),
            List.of(Path.of("test.groovy"))
        );

        GeneratedModelResult result = generator.generate(ruleSet);
        String ili = result.iliContent();

        int posA = ili.indexOf("    AModel");
        int posG = ili.indexOf("    GroovyValidationRuntime");
        int posZ = ili.indexOf("    ZModel");

        assertTrue(posA < posG, "AModel should come before GroovyValidationRuntime");
        assertTrue(posG < posZ, "GroovyValidationRuntime should come before ZModel");
    }

    @Test
    void parseScopedName() {
        ValidationModelGenerator gen = new ValidationModelGenerator();

        var parsed1 = gen.parseScopedName("Model.Topic.Class");
        assertEquals("Model", parsed1.model());
        assertEquals("Topic", parsed1.topic());
        assertEquals("Class", parsed1.className());

        var parsed2 = gen.parseScopedName("Model.Topic");
        assertEquals("Model", parsed2.model());
        assertEquals("Topic", parsed2.topic());
        assertEquals("", parsed2.className());

        var parsed3 = gen.parseScopedName("Model");
        assertEquals("Model", parsed3.model());
        assertEquals("", parsed3.topic());
        assertEquals("", parsed3.className());
    }
}

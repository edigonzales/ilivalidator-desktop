package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleDefinition;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSeverity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GroovyRuleCompilerTest {

    private GroovyRuleCompiler compiler = new GroovyRuleCompiler();

    @AfterEach
    void tearDown() {
        compiler.close();
    }

    private Path resource(String name) {
        return Path.of("src/test/resources/ch/interlis/ilivalidatordesktop/validation/groovy/" + name);
    }

    @Test
    void compileSingleRule() {
        RuleCompilationResult result = compiler.compile(resource("valid-single-rule.groovy"));
        assertTrue(result.success());
        assertTrue(result.ruleSet().isPresent());

        RuleSet ruleSet = result.ruleSet().get();
        assertEquals(1, ruleSet.size());
        RuleDefinition rule = ruleSet.rules().get(0);
        assertEquals("title-present", rule.id().value());
        assertEquals("The title is required.", rule.message());
        assertEquals(RuleSeverity.ERROR, rule.severity());
        assertEquals(1, rule.targets().size());
        assertEquals("Example.Topic.Dataset", rule.targets().get(0).scopedName());
        assertTrue(rule.where().isEmpty());
        assertNotNull(rule.check());
    }

    @Test
    void compileMultipleRules() {
        RuleCompilationResult result = compiler.compile(resource("valid-multiple-rules.groovy"));
        assertTrue(result.success());
        assertTrue(result.ruleSet().isPresent());

        RuleSet ruleSet = result.ruleSet().get();
        assertEquals(2, ruleSet.size());

        List<String> ids = ruleSet.rules().stream()
            .map(r -> r.id().value())
            .toList();
        assertTrue(ids.contains("title-present"));
        assertTrue(ids.contains("identifier-present"));
    }

    @Test
    void compileMultipleTargets() {
        RuleCompilationResult result = compiler.compile(resource("valid-multiple-targets.groovy"));
        assertTrue(result.success());
        assertTrue(result.ruleSet().isPresent());

        RuleSet ruleSet = result.ruleSet().get();
        assertEquals(1, ruleSet.size());

        RuleDefinition rule = ruleSet.rules().get(0);
        assertEquals(2, rule.targets().size());
        assertEquals("Catalog.Topic.Dataset", rule.targets().get(0).scopedName());
        assertEquals("Catalog.Topic.DatasetSeries", rule.targets().get(1).scopedName());
    }

    @Test
    void compileWithWhereClause() {
        RuleCompilationResult result = compiler.compile(resource("valid-where-clause.groovy"));
        assertTrue(result.success());
        assertTrue(result.ruleSet().isPresent());

        RuleSet ruleSet = result.ruleSet().get();
        assertEquals(1, ruleSet.size());

        RuleDefinition rule = ruleSet.rules().get(0);
        assertTrue(rule.where().isPresent());
        assertNotNull(rule.check());
    }

    @Test
    void compileWarningSeverity() {
        RuleCompilationResult result = compiler.compile(resource("valid-warning-severity.groovy"));
        assertTrue(result.success());
        assertTrue(result.ruleSet().isPresent());

        RuleSet ruleSet = result.ruleSet().get();
        assertEquals(1, ruleSet.size());
        assertEquals(RuleSeverity.WARNING, ruleSet.rules().get(0).severity());
    }

    @Test
    void syntaxErrorsAreReported() {
        RuleCompilationResult result = compiler.compile(resource("invalid-syntax.groovy"));
        assertFalse(result.success());
        assertTrue(result.ruleSet().isEmpty());
        assertFalse(result.diagnostics().isEmpty());
    }

    @Test
    void missingMessageIsDetected() {
        RuleCompilationResult result = compiler.compile(resource("invalid-no-message.groovy"));
        assertFalse(result.success());
        assertFalse(result.diagnostics().isEmpty());
        String combined = result.diagnostics().stream()
            .map(RuleCompilationResult.Diagnostic::message)
            .reduce("", (a, b) -> a + b);
        assertTrue(combined.contains("message is required"),
            "Expected 'message is required' in diagnostics, got: " + combined);
    }

    @Test
    void missingCheckIsDetected() {
        RuleCompilationResult result = compiler.compile(resource("invalid-no-check.groovy"));
        assertFalse(result.success());
        assertFalse(result.diagnostics().isEmpty());
        String combined = result.diagnostics().stream()
            .map(RuleCompilationResult.Diagnostic::message)
            .reduce("", (a, b) -> a + b);
        assertTrue(combined.contains("check is required"),
            "Expected 'check is required' in diagnostics, got: " + combined);
    }

    @Test
    void missingTargetIsDetected() {
        RuleCompilationResult result = compiler.compile(resource("invalid-no-target.groovy"));
        assertFalse(result.success());
        assertFalse(result.diagnostics().isEmpty());
        String combined = result.diagnostics().stream()
            .map(RuleCompilationResult.Diagnostic::message)
            .reduce("", (a, b) -> a + b);
        assertTrue(combined.contains("target class is required"),
            "Expected 'target class is required' in diagnostics, got: " + combined);
    }

    @Test
    void duplicateIdsAreDetected() {
        RuleCompilationResult result = compiler.compile(resource("invalid-duplicate-id.groovy"));
        assertFalse(result.success());
        assertFalse(result.diagnostics().isEmpty());
        String combined = result.diagnostics().stream()
            .map(RuleCompilationResult.Diagnostic::message)
            .reduce("", (a, b) -> a + b);
        assertTrue(combined.contains("Duplicate rule id"),
            "Expected 'Duplicate rule id' in diagnostics, got: " + combined);
    }

    @Test
    void nullFileReturnsError() {
        RuleCompilationResult result = compiler.compile((Path) null);
        assertFalse(result.success());
        assertFalse(result.diagnostics().isEmpty());
        assertTrue(result.diagnostics().get(0).message().contains("null"));
    }

    @Test
    void nonExistentFileReturnsError() {
        RuleCompilationResult result = compiler.compile(
            Path.of("src/test/resources/non-existent.groovy"));
        assertFalse(result.success());
        assertFalse(result.diagnostics().isEmpty());
        assertTrue(result.diagnostics().get(0).code().contains("COMPILE_IO"));
    }

    @Test
    void ruleSetHasDeterministicHash() {
        RuleCompilationResult r1 = compiler.compile(resource("valid-single-rule.groovy"));
        RuleCompilationResult r2 = compiler.compile(resource("valid-single-rule.groovy"));

        assertTrue(r1.success() && r2.success());
        assertEquals(r1.ruleSet().get().contentHash(), r2.ruleSet().get().contentHash());
    }

    @Test
    void ruleSetSourcesContainsFile() {
        RuleCompilationResult result = compiler.compile(resource("valid-single-rule.groovy"));
        assertTrue(result.success());
        assertEquals(1, result.ruleSet().get().sourceFiles().size());
    }
}

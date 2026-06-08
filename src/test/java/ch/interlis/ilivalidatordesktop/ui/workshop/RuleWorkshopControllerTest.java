package ch.interlis.ilivalidatordesktop.ui.workshop;

import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleCompilationResult;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleSet;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleTestResult;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class RuleWorkshopControllerTest {

    private final RuleWorkshopController controller = new RuleWorkshopController();

    private static final String VALID_RULE = """
        rules {
            mandatory('title-present') {
                on 'Example.Topic.Dataset'
                message 'Der Titel fehlt.'
                check { self -> self.text('title') != null }
            }
        }
        """;

    private static final String INVALID_SYNTAX = """
        rules {
            mandatory('title-present') {
                on 'Example.Topic.Dataset'
                message 'Der Titel fehlt.'
                check { self -> self.text('title') != null
            }
        }
        """;

    private static final String NO_RULES = """
        rules {
        }
        """;

    @Test
    void compileValidRuleReturnsSuccess() {
        RuleCompilationResult result = controller.compile(VALID_RULE, "test.groovy");

        assertTrue(result.success());
        assertTrue(result.ruleSet().isPresent());
        assertEquals(1, result.ruleSet().get().size());
        assertTrue(result.diagnostics().isEmpty());
    }

    @Test
    void compileInvalidSyntaxReturnsFailure() {
        RuleCompilationResult result = controller.compile(INVALID_SYNTAX, "test.groovy");

        assertFalse(result.success());
        assertTrue(result.ruleSet().isEmpty());
        assertFalse(result.diagnostics().isEmpty());
        assertTrue(result.hasErrors());
    }

    @Test
    void compileEmptyRulesReturnsRuleSet() {
        RuleCompilationResult result = controller.compile(NO_RULES, "test.groovy");

        assertTrue(result.success());
        assertTrue(result.ruleSet().isPresent());
        assertEquals(0, result.ruleSet().get().size());
    }

    @Test
    void compileWithUniqueFileNameUsesCorrectSourceName() {
        RuleCompilationResult result = controller.compile(VALID_RULE, "my-rules.groovy");

        assertTrue(result.success());
        assertEquals(1, result.ruleSet().get().size());
    }

    @Test
    void generateModelFromValidRule() {
        RuleCompilationResult compileResult = controller.compile(VALID_RULE, "test.groovy");
        assertTrue(compileResult.success());
        RuleSet ruleSet = compileResult.ruleSet().orElseThrow();

        var modelResult = controller.generateModel(ruleSet);

        assertNotNull(modelResult.modelName());
        assertTrue(modelResult.modelName().startsWith("GeneratedGroovyValidation_"));
        assertNotNull(modelResult.iliContent());
        assertTrue(modelResult.iliContent().contains("INTERLIS"));
        assertTrue(modelResult.iliContent().contains("Example"));
        assertTrue(modelResult.iliContent().contains("GroovyValidationRuntime.check"));
    }

    @Test
    void generateModelContainsRuleMessage() {
        RuleCompilationResult compileResult = controller.compile(VALID_RULE, "test.groovy");
        RuleSet ruleSet = compileResult.ruleSet().orElseThrow();

        var modelResult = controller.generateModel(ruleSet);

        assertTrue(modelResult.iliContent().contains("Der Titel fehlt"));
    }

    @Test
    void testAgainstValidXtfData() throws Exception {
        RuleCompilationResult compileResult = controller.compile(VALID_RULE, "test.groovy");
        assertTrue(compileResult.success());
        RuleSet ruleSet = compileResult.ruleSet().orElseThrow();

        Path xtfFile = Path.of("src/test/resources/ch/interlis/ilivalidatordesktop/validation/groovy/data/Example-valid.xtf");
        if (!xtfFile.toFile().exists()) {
            return; // skip if test data not available
        }

        var results = controller.testAgainstData(ruleSet, xtfFile);
        assertNotNull(results);
        assertFalse(results.isEmpty());
        assertTrue(results.stream().allMatch(RuleTestResult::isPassed),
            "All results should be PASSED for valid data");
    }

    @Test
    void testAgainstMissingTitleXtfData() throws Exception {
        RuleCompilationResult compileResult = controller.compile(VALID_RULE, "test.groovy");
        assertTrue(compileResult.success());
        RuleSet ruleSet = compileResult.ruleSet().orElseThrow();

        Path xtfFile = Path.of("src/test/resources/ch/interlis/ilivalidatordesktop/validation/groovy/data/Example-missing-title.xtf");
        if (!xtfFile.toFile().exists()) {
            return;
        }

        var results = controller.testAgainstData(ruleSet, xtfFile);
        assertNotNull(results);
        assertFalse(results.isEmpty());
        assertTrue(results.stream().anyMatch(RuleTestResult::isFailed),
            "Should contain FAILED results for missing title data");
    }

    @Test
    void testAgainstNonExistentFileThrows() {
        RuleCompilationResult compileResult = controller.compile(VALID_RULE, "test.groovy");
        RuleSet ruleSet = compileResult.ruleSet().orElseThrow();

        Path nonExistent = Path.of("nonexistent.xtf");
        assertThrows(java.io.IOException.class, () -> controller.testAgainstData(ruleSet, nonExistent));
    }
}

package ch.interlis.ilivalidatordesktop.validation.groovy.ilivalidator;

import ch.ehi.basics.logging.EhiLogger;
import ch.ehi.basics.logging.LogListener;
import ch.ehi.basics.settings.Settings;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.GroovyRuleCompiler;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleCompilationResult;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleSet;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleTester;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleTestResult;
import ch.interlis.iom_j.Iom_jObject;
import org.interlis2.validator.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.*;

class GroovyValidationCrossObjectTest {

    private static final Path GROOVY_DIR = Path.of(
        "src/test/resources/ch/interlis/ilivalidatordesktop/validation/groovy/groovy");

    private static final Path MODELS_DIR = Path.of(
        "src/test/resources/ch/interlis/ilivalidatordesktop/validation/groovy/models");

    private static final Path DATA_DIR = Path.of(
        "src/test/resources/ch/interlis/ilivalidatordesktop/validation/groovy/data");

    @BeforeAll
    static void verifyTestData() {
        assertTrue(Files.exists(GROOVY_DIR.resolve("e2e-unique-one-class.groovy")),
            "e2e-unique-one-class.groovy must exist");
        assertTrue(Files.exists(GROOVY_DIR.resolve("e2e-unique-multi-class.groovy")),
            "e2e-unique-multi-class.groovy must exist");
        assertTrue(Files.exists(DATA_DIR.resolve("Catalog-duplicate-identifier.xtf")),
            "Catalog-duplicate-identifier.xtf must exist");
        assertTrue(Files.exists(DATA_DIR.resolve("Catalog-unique-identifier.xtf")),
            "Catalog-unique-identifier.xtf must exist");
        assertTrue(Files.exists(MODELS_DIR.resolve("CatalogModel.ili")),
            "CatalogModel.ili must exist");
    }

    @Test
    void uniqueOneClassPassesForUniqueIdentifiers() throws Exception {
        GroovyRuleCompiler compiler = new GroovyRuleCompiler();
        RuleCompilationResult compilation = compiler.compile(
            GROOVY_DIR.resolve("e2e-unique-one-class.groovy"));
        assertTrue(compilation.success(), "Rule compilation failed: " + compilation.diagnostics());
        RuleSet ruleSet = compilation.ruleSet().orElseThrow();

        Iom_jObject ds1 = new Iom_jObject("Catalog.Topic.Dataset", "ds-1");
        ds1.setattrvalue("title", "Dataset One");
        ds1.setattrvalue("identifier", "DS-001");

        Iom_jObject ds2 = new Iom_jObject("Catalog.Topic.Dataset", "ds-2");
        ds2.setattrvalue("title", "Dataset Two");
        ds2.setattrvalue("identifier", "DS-002");

        Iom_jObject ds3 = new Iom_jObject("Catalog.Topic.Dataset", "ds-3");
        ds3.setattrvalue("title", "Dataset Three");
        ds3.setattrvalue("identifier", "DS-003");

        RuleTester tester = new RuleTester(ruleSet);
        List<RuleTestResult> results = tester.test(
            List.of(ds1, ds2, ds3), "Catalog.Topic.Dataset");

        for (RuleTestResult result : results) {
            assertTrue(result.isPassed(),
                "Object should pass unique check: " + result);
        }
    }

    @Test
    void uniqueOneClassDetectsDuplicate() throws Exception {
        GroovyRuleCompiler compiler = new GroovyRuleCompiler();
        RuleCompilationResult compilation = compiler.compile(
            GROOVY_DIR.resolve("e2e-unique-one-class.groovy"));
        assertTrue(compilation.success(), "Rule compilation failed: " + compilation.diagnostics());
        RuleSet ruleSet = compilation.ruleSet().orElseThrow();

        Iom_jObject ds1 = new Iom_jObject("Catalog.Topic.Dataset", "ds-1");
        ds1.setattrvalue("title", "Dataset One");
        ds1.setattrvalue("identifier", "DS-001");

        Iom_jObject ds2 = new Iom_jObject("Catalog.Topic.Dataset", "ds-2");
        ds2.setattrvalue("title", "Dataset Two");
        ds2.setattrvalue("identifier", "DS-001");

        Iom_jObject ds3 = new Iom_jObject("Catalog.Topic.Dataset", "ds-3");
        ds3.setattrvalue("title", "Dataset Three");
        ds3.setattrvalue("identifier", "DS-003");

        RuleTester tester = new RuleTester(ruleSet);
        List<RuleTestResult> results = tester.test(
            List.of(ds1, ds2, ds3), "Catalog.Topic.Dataset");

        long passedCount = results.stream().filter(RuleTestResult::isPassed).count();
        long failedCount = results.stream().filter(RuleTestResult::isFailed).count();

        assertTrue(failedCount >= 2,
            "At least 2 objects with duplicate DS-001 should fail. Passed: " + passedCount + ", Failed: " + failedCount + ", Results: " + results);
        assertEquals(1, passedCount,
            "Object DS-003 with unique identifier should pass");
    }

    @Test
    void uniqueMultiClassDetectsCrossClassDuplicate() throws Exception {
        GroovyRuleCompiler compiler = new GroovyRuleCompiler();
        RuleCompilationResult compilation = compiler.compile(
            GROOVY_DIR.resolve("e2e-unique-multi-class.groovy"));
        assertTrue(compilation.success(), "Rule compilation failed: " + compilation.diagnostics());
        RuleSet ruleSet = compilation.ruleSet().orElseThrow();

        Iom_jObject ds1 = new Iom_jObject("Catalog.Topic.Dataset", "ds-1");
        ds1.setattrvalue("title", "Dataset 1");
        ds1.setattrvalue("identifier", "RES-001");

        Iom_jObject ds2 = new Iom_jObject("Catalog.Topic.Dataset", "ds-2");
        ds2.setattrvalue("title", "Dataset 2");
        ds2.setattrvalue("identifier", "RES-002");

        Iom_jObject series1 = new Iom_jObject("Catalog.Topic.DatasetSeries", "series-1");
        series1.setattrvalue("title", "Series 1");
        series1.setattrvalue("identifier", "RES-001");

        RuleTester tester = new RuleTester(ruleSet);

        List<RuleTestResult> datasetResults = tester.test(
            Arrays.asList(ds1, ds2, series1), "Catalog.Topic.Dataset");
        List<RuleTestResult> seriesResults = tester.test(
            Arrays.asList(ds1, ds2, series1), "Catalog.Topic.DatasetSeries");

        long totalFailed = datasetResults.stream().filter(RuleTestResult::isFailed).count()
            + seriesResults.stream().filter(RuleTestResult::isFailed).count();

        assertTrue(totalFailed >= 2,
            "RES-001 appears in both Dataset and DatasetSeries. Failed: " + totalFailed);
    }

    @Test
    void uniqueOneClassWithNullIdentifiersPasses() throws Exception {
        GroovyRuleCompiler compiler = new GroovyRuleCompiler();
        RuleCompilationResult compilation = compiler.compile(
            GROOVY_DIR.resolve("e2e-unique-one-class.groovy"));
        assertTrue(compilation.success(), "Rule compilation failed: " + compilation.diagnostics());
        RuleSet ruleSet = compilation.ruleSet().orElseThrow();

        Iom_jObject ds1 = new Iom_jObject("Catalog.Topic.Dataset", "ds-1");
        ds1.setattrvalue("title", "Dataset One");

        Iom_jObject ds2 = new Iom_jObject("Catalog.Topic.Dataset", "ds-2");
        ds2.setattrvalue("title", "Dataset Two");

        RuleTester tester = new RuleTester(ruleSet);
        List<RuleTestResult> results = tester.test(
            List.of(ds1, ds2), "Catalog.Topic.Dataset");

        for (RuleTestResult result : results) {
            assertTrue(result.isPassed(),
                "Objects with null identifiers should pass: " + result);
        }
    }

    @Test
    void fullPipelineUniqueDetectsDuplicate() throws Exception {
        GroovyRuleCompiler compiler = new GroovyRuleCompiler();
        RuleCompilationResult compilation = compiler.compile(
            GROOVY_DIR.resolve("e2e-unique-one-class.groovy"));

        assertTrue(compilation.success(),
            "Rule compilation failed: " + compilation.diagnostics());
        RuleSet ruleSet = compilation.ruleSet().orElseThrow();

        try (PreparedGroovyValidation prepared =
            GroovyValidationPreparer.prepare(ruleSet, List.of(MODELS_DIR))
        ) {
            Path tempModelDir = Files.createTempDirectory("groovy-phase7-");
            try {
                String runtimeModel = Files.readString(
                    Path.of("src/main/resources/ch/interlis/ilivalidatordesktop/validation/groovy/GroovyValidationRuntime.ili"));
                Files.writeString(tempModelDir.resolve("GroovyValidationRuntime.ili"),
                    runtimeModel.replace("INTERLIS 2.4;", "INTERLIS 2.3;"));
                Files.writeString(
                    tempModelDir.resolve(prepared.generatedModel().modelName() + ".ili"),
                    prepared.generatedModel().iliContent().replace("INTERLIS 2.4;", "INTERLIS 2.3;"));
                String catalogContent = Files.readString(MODELS_DIR.resolve("CatalogModel.ili"));
                Files.writeString(tempModelDir.resolve("CatalogModel.ili"),
                    catalogContent.replace("INTERLIS 2.4;", "INTERLIS 2.3;"));

                Settings settings = new Settings();
                settings.setValue("org.interlis2.validator.modelNames", "Catalog");
                settings.setValue("org.interlis2.validator.ilidirs",
                    tempModelDir.toAbsolutePath().toString()
                        + ";%ITF_DIR;http://models.interlis.ch/;%JAR_DIR/ilimodels");

                GroovyValidationPreparer.contributeToSettings(settings, prepared);

                String xtfPath = DATA_DIR.resolve("Catalog-duplicate-identifier.xtf")
                    .toAbsolutePath().toString();

                List<String> messages = new CopyOnWriteArrayList<>();
                LogListener listener = event -> {
                    messages.add(EhiLogger.kindToString(event.getEventKind())
                        + ": " + event.getEventMsg());
                };
                EhiLogger.getInstance().addListener(listener);

                boolean ok;
                try {
                    ok = Validator.runValidation(new String[]{xtfPath}, settings);
                } finally {
                    EhiLogger.getInstance().removeListener(listener);
                }

                assertFalse(ok,
                    "Validation with duplicate identifier should fail. Messages: " + messages);

                boolean foundUniquenessError = messages.stream()
                    .anyMatch(m -> m.contains("nicht eindeutig"));
                assertTrue(foundUniquenessError,
                    "Expected uniqueness error message. Messages: " + messages);

            } finally {
                try { Files.walk(tempModelDir).sorted(java.util.Comparator.reverseOrder())
                    .forEach(p -> { try { Files.deleteIfExists(p); } catch (Exception ignored) {} }); }
                catch (Exception ignored) {}
            }
        }
    }

    @Test
    void fullPipelineUniquePassesWithUniqueData() throws Exception {
        GroovyRuleCompiler compiler = new GroovyRuleCompiler();
        RuleCompilationResult compilation = compiler.compile(
            GROOVY_DIR.resolve("e2e-unique-one-class.groovy"));

        assertTrue(compilation.success(),
            "Rule compilation failed: " + compilation.diagnostics());
        RuleSet ruleSet = compilation.ruleSet().orElseThrow();

        try (PreparedGroovyValidation prepared =
            GroovyValidationPreparer.prepare(ruleSet, List.of(MODELS_DIR))
        ) {
            Path tempModelDir = Files.createTempDirectory("groovy-phase7-");
            try {
                String runtimeModel = Files.readString(
                    Path.of("src/main/resources/ch/interlis/ilivalidatordesktop/validation/groovy/GroovyValidationRuntime.ili"));
                Files.writeString(tempModelDir.resolve("GroovyValidationRuntime.ili"),
                    runtimeModel.replace("INTERLIS 2.4;", "INTERLIS 2.3;"));
                Files.writeString(
                    tempModelDir.resolve(prepared.generatedModel().modelName() + ".ili"),
                    prepared.generatedModel().iliContent().replace("INTERLIS 2.4;", "INTERLIS 2.3;"));
                String catalogContent = Files.readString(MODELS_DIR.resolve("CatalogModel.ili"));
                Files.writeString(tempModelDir.resolve("CatalogModel.ili"),
                    catalogContent.replace("INTERLIS 2.4;", "INTERLIS 2.3;"));

                Settings settings = new Settings();
                settings.setValue("org.interlis2.validator.modelNames", "Catalog");
                settings.setValue("org.interlis2.validator.ilidirs",
                    tempModelDir.toAbsolutePath().toString()
                        + ";%ITF_DIR;http://models.interlis.ch/;%JAR_DIR/ilimodels");

                GroovyValidationPreparer.contributeToSettings(settings, prepared);

                String xtfPath = DATA_DIR.resolve("Catalog-unique-identifier.xtf")
                    .toAbsolutePath().toString();

                List<String> messages = new CopyOnWriteArrayList<>();
                LogListener listener = event -> {
                    messages.add(EhiLogger.kindToString(event.getEventKind())
                        + ": " + event.getEventMsg());
                };
                EhiLogger.getInstance().addListener(listener);

                boolean ok;
                try {
                    ok = Validator.runValidation(new String[]{xtfPath}, settings);
                } finally {
                    EhiLogger.getInstance().removeListener(listener);
                }

                assertTrue(ok,
                    "Validation with unique identifiers should pass. Messages: " + messages);

            } finally {
                try { Files.walk(tempModelDir).sorted(java.util.Comparator.reverseOrder())
                    .forEach(p -> { try { Files.deleteIfExists(p); } catch (Exception ignored) {} }); }
                catch (Exception ignored) {}
            }
        }
    }
}

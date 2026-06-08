package ch.interlis.ilivalidatordesktop.validation.groovy.ilivalidator;

import ch.ehi.basics.logging.EhiLogger;
import ch.ehi.basics.logging.LogListener;
import ch.ehi.basics.settings.Settings;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.GroovyRuleCompiler;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleCompilationResult;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleSet;
import org.interlis2.validator.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.*;

class GroovyValidationIntegrationTest {

    private static final Path MODELS_DIR = Path.of(
        "src/test/resources/ch/interlis/ilivalidatordesktop/validation/groovy/models");

    private static final Path DATA_DIR = Path.of(
        "src/test/resources/ch/interlis/ilivalidatordesktop/validation/groovy/data");

    private static final Path GROOVY_DIR = Path.of(
        "src/test/resources/ch/interlis/ilivalidatordesktop/validation/groovy/groovy");

    @BeforeAll
    static void verifyTestData() {
        assertTrue(Files.exists(MODELS_DIR.resolve("ExampleModel.ili")),
            "Test model must exist: ExampleModel.ili");
        assertTrue(Files.exists(DATA_DIR.resolve("Example-valid.xtf")),
            "Test data must exist: Example-valid.xtf");
        assertTrue(Files.exists(DATA_DIR.resolve("Example-missing-title.xtf")),
            "Test data must exist: Example-missing-title.xtf");
        assertTrue(Files.exists(GROOVY_DIR.resolve("e2e-title-present.groovy")),
            "Test rule must exist: e2e-title-present.groovy");
    }

    @Test
    void inlineConstraintProducesValidationError() throws Exception {
        Path tempModelDir = Files.createTempDirectory("groovy-inline-model-");

        String runtimeModel = Files.readString(
            Path.of("src/main/resources/ch/interlis/ilivalidatordesktop/validation/groovy/GroovyValidationRuntime.ili"));

        String exampleModelContent = Files.readString(
            MODELS_DIR.resolve("ExampleModel.ili"));

        // Embed constraint directly into the Example model's class
        String modifiedModel = exampleModelContent.replace(
            "status : (draft, published, archived);",
            "status : (draft, published, archived);\n"
                + "      MANDATORY CONSTRAINT\n"
                + "        GroovyValidationRuntime.check(\"title-present\");"
        );

        try {
            // Write GroovyValidationRuntime model (convert to 2.3 to match XTF)
            String runtimeModel23 = runtimeModel.replace("INTERLIS 2.4;", "INTERLIS 2.3;");
            Files.writeString(tempModelDir.resolve("GroovyValidationRuntime.ili"),
                runtimeModel23);
            // Write modified Example model as 2.3 (to match XTF 2.3 format)
            String modifiedModel23 = modifiedModel.replace("INTERLIS 2.4;", "INTERLIS 2.3;");
            Files.writeString(tempModelDir.resolve("ExampleModel.ili"),
                modifiedModel23);

            Settings settings = new Settings();
            settings.setValue("org.interlis2.validator.modelNames", "Example;GroovyValidationRuntime");
            settings.setValue("org.interlis2.validator.ilidirs",
                tempModelDir.toAbsolutePath().toString()
                    + ";%ITF_DIR;http://models.interlis.ch/;%JAR_DIR/ilimodels");

            Map<String, Class<?>> customFunctions = Map.of(
                "GroovyValidationRuntime.check",
                AlwaysFailFunction.class
            );
            settings.setTransientObject(
                ch.interlis.iox_j.validator.Validator.CONFIG_CUSTOM_FUNCTIONS,
                customFunctions
            );

        String xtfPath = DATA_DIR.resolve("Example-valid.xtf")
                .toAbsolutePath().toString();

            List<String> messages = new CopyOnWriteArrayList<>();
            LogListener listener = event -> {
                String kind = EhiLogger.kindToString(event.getEventKind());
                messages.add(kind + ": " + event.getEventMsg());
            };
            EhiLogger.getInstance().addListener(listener);

            boolean ok;
            try {
                ok = Validator.runValidation(new String[]{xtfPath}, settings);
            } finally {
                EhiLogger.getInstance().removeListener(listener);
            }

            assertFalse(ok,
                "Validation should fail with AlwaysFailFunction. Messages: " + messages);

        } finally {
            try { Files.walk(tempModelDir).sorted(java.util.Comparator.reverseOrder())
                .forEach(p -> { try { Files.deleteIfExists(p); } catch (Exception ignored) {} }); }
            catch (Exception ignored) {}
        }
    }

    public static final class AlwaysFailFunction implements ch.interlis.iox_j.validator.InterlisFunction {
        @Override public void init(ch.interlis.ili2c.metamodel.TransferDescription td, ch.ehi.basics.settings.Settings settings, ch.interlis.iox.IoxValidationConfig config, ch.interlis.iox_j.validator.ObjectPool pool, ch.interlis.iox_j.logging.LogEventFactory lef) {
        }
        @Override public ch.interlis.iox_j.validator.Value evaluate(String vk, String us, ch.interlis.iom.IomObject main, ch.interlis.iox_j.validator.Value[] args) {
            return new ch.interlis.iox_j.validator.Value(false);
        }
        @Override public String getQualifiedIliName() {
            return "GroovyValidationRuntime.check";
        }
    }

    @Test
    void generatedContractedModelProducesValidationError() throws Exception {
        // Full end-to-end: compile Groovy rule → generate ILI model → validate with ilivalidator
        GroovyRuleCompiler compiler = new GroovyRuleCompiler();
        RuleCompilationResult compilation = compiler.compile(
            GROOVY_DIR.resolve("e2e-title-present.groovy"));

        assertTrue(compilation.success(),
            "Rule compilation failed: " + compilation.diagnostics());
        RuleSet ruleSet = compilation.ruleSet().orElseThrow();

        try (PreparedGroovyValidation prepared =
            GroovyValidationPreparer.prepare(ruleSet, List.of(MODELS_DIR))
        ) {
            Path tempModelDir = Files.createTempDirectory("groovy-e2e-test-");
            try {
                // Read original runtime model
                String runtimeModel = Files.readString(
                    Path.of("src/main/resources/ch/interlis/ilivalidatordesktop/validation/groovy/GroovyValidationRuntime.ili"));
                // Copy runtime model, convert to 2.3
                String runtimeModel23 = runtimeModel.replace("INTERLIS 2.4;", "INTERLIS 2.3;");
                Files.writeString(tempModelDir.resolve("GroovyValidationRuntime.ili"), runtimeModel23);

                // Generated model, convert to 2.3
                String generatedContent23 = prepared.generatedModel().iliContent()
                    .replace("INTERLIS 2.4;", "INTERLIS 2.3;");
                Files.writeString(
                    tempModelDir.resolve(prepared.generatedModel().modelName() + ".ili"),
                    generatedContent23);

                // Copy ExampleModel as 2.3 (to match XTF 2.3 format)
                String exampleContent = Files.readString(MODELS_DIR.resolve("ExampleModel.ili"));
                String example23 = exampleContent.replace("INTERLIS 2.4;", "INTERLIS 2.3;");
                Files.writeString(tempModelDir.resolve("ExampleModel.ili"), example23);

                Settings settings = new Settings();
                settings.setValue("org.interlis2.validator.modelNames",
                    "Example;GroovyValidationRuntime;" + prepared.generatedModel().modelName());
                settings.setValue("org.interlis2.validator.ilidirs",
                    tempModelDir.toAbsolutePath().toString()
                        + ";%ITF_DIR;http://models.interlis.ch/;%JAR_DIR/ilimodels");

                Map<String, Class<?>> customFunctions = Map.of(
                    "GroovyValidationRuntime.check",
                    AlwaysFailFunction.class
                );
                settings.setTransientObject(
                    ch.interlis.iox_j.validator.Validator.CONFIG_CUSTOM_FUNCTIONS,
                    customFunctions
                );

                String xtfPath = DATA_DIR.resolve("Example-missing-title.xtf")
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
                    "Validation should fail because AlwaysFailFunction returns false. Messages: " + messages);

            } finally {
                try { Files.walk(tempModelDir).sorted(java.util.Comparator.reverseOrder())
                    .forEach(p -> { try { Files.deleteIfExists(p); } catch (Exception ignored) {} }); }
                catch (Exception ignored) {}
            }
        }
    }

    @Test
    void compileGroovyRuleToRuleSet() throws Exception {
        GroovyRuleCompiler compiler = new GroovyRuleCompiler();
        RuleCompilationResult result = compiler.compile(
            GROOVY_DIR.resolve("e2e-title-present.groovy"));

        assertTrue(result.success(),
            "Rule should compile: " + result.diagnostics());
        assertTrue(result.ruleSet().isPresent());
        assertEquals(1, result.ruleSet().get().rules().size());
    }

    @Test
    void groovyRuleExecutesAgainstIomObject() throws Exception {
        GroovyRuleCompiler compiler = new GroovyRuleCompiler();
        RuleCompilationResult compilation = compiler.compile(
            GROOVY_DIR.resolve("e2e-title-present.groovy"));
        RuleSet ruleSet = compilation.ruleSet().orElseThrow();

        ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleTester tester =
            new ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleTester(ruleSet);

        ch.interlis.iom_j.Iom_jObject objWithTitle = new ch.interlis.iom_j.Iom_jObject(
            "Example.Topic.Dataset", "test1");
        objWithTitle.setattrvalue("title", "A title");
        var resultsWithTitle = tester.test(objWithTitle, "Example.Topic.Dataset");
        assertTrue(resultsWithTitle.stream().allMatch(r -> r.isPassed()),
            "Object with title should pass: " + resultsWithTitle);

        ch.interlis.iom_j.Iom_jObject objWithoutTitle = new ch.interlis.iom_j.Iom_jObject(
            "Example.Topic.Dataset", "test2");
        var resultsWithoutTitle = tester.test(objWithoutTitle, "Example.Topic.Dataset");
        assertTrue(resultsWithoutTitle.stream().anyMatch(r -> r.isFailed()),
            "Object without title should fail: " + resultsWithoutTitle);
    }

    @Test
    void e2eWithRealPluginValidData() throws Exception {
        GroovyRuleCompiler compiler = new GroovyRuleCompiler();
        RuleCompilationResult compilation = compiler.compile(
            GROOVY_DIR.resolve("e2e-title-present.groovy"));

        assertTrue(compilation.success(),
            "Rule compilation failed: " + compilation.diagnostics());
        RuleSet ruleSet = compilation.ruleSet().orElseThrow();

        try (PreparedGroovyValidation prepared =
            GroovyValidationPreparer.prepare(ruleSet, List.of(MODELS_DIR))
        ) {
            Path tempModelDir = Files.createTempDirectory("groovy-phase5-");
            try {
                String runtimeModel = Files.readString(
                    Path.of("src/main/resources/ch/interlis/ilivalidatordesktop/validation/groovy/GroovyValidationRuntime.ili"));
                Files.writeString(tempModelDir.resolve("GroovyValidationRuntime.ili"),
                    runtimeModel.replace("INTERLIS 2.4;", "INTERLIS 2.3;"));
                Files.writeString(
                    tempModelDir.resolve(prepared.generatedModel().modelName() + ".ili"),
                    prepared.generatedModel().iliContent().replace("INTERLIS 2.4;", "INTERLIS 2.3;"));
                String exampleContent = Files.readString(MODELS_DIR.resolve("ExampleModel.ili"));
                Files.writeString(tempModelDir.resolve("ExampleModel.ili"),
                    exampleContent.replace("INTERLIS 2.4;", "INTERLIS 2.3;"));

                Settings settings = new Settings();
                settings.setValue("org.interlis2.validator.modelNames",
                    "Example;GroovyValidationRuntime;" + prepared.generatedModel().modelName());
                settings.setValue("org.interlis2.validator.ilidirs",
                    tempModelDir.toAbsolutePath().toString()
                        + ";%ITF_DIR;http://models.interlis.ch/;%JAR_DIR/ilimodels");

                GroovyValidationPreparer.contributeToSettings(settings, prepared);

                String xtfPath = DATA_DIR.resolve("Example-valid.xtf")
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
                    "Valid data should pass with Groovy rules. Messages: " + messages);

            } finally {
                try { Files.walk(tempModelDir).sorted(java.util.Comparator.reverseOrder())
                    .forEach(p -> { try { Files.deleteIfExists(p); } catch (Exception ignored) {} }); }
                catch (Exception ignored) {}
            }
        }
    }

    @Test
    void e2eWithRealPluginInvalidData() throws Exception {
        GroovyRuleCompiler compiler = new GroovyRuleCompiler();
        RuleCompilationResult compilation = compiler.compile(
            GROOVY_DIR.resolve("e2e-title-present.groovy"));

        assertTrue(compilation.success(),
            "Rule compilation failed: " + compilation.diagnostics());
        RuleSet ruleSet = compilation.ruleSet().orElseThrow();

        try (PreparedGroovyValidation prepared =
            GroovyValidationPreparer.prepare(ruleSet, List.of(MODELS_DIR))
        ) {
            Path tempModelDir = Files.createTempDirectory("groovy-phase5-");
            try {
                String runtimeModel = Files.readString(
                    Path.of("src/main/resources/ch/interlis/ilivalidatordesktop/validation/groovy/GroovyValidationRuntime.ili"));
                Files.writeString(tempModelDir.resolve("GroovyValidationRuntime.ili"),
                    runtimeModel.replace("INTERLIS 2.4;", "INTERLIS 2.3;"));
                Files.writeString(
                    tempModelDir.resolve(prepared.generatedModel().modelName() + ".ili"),
                    prepared.generatedModel().iliContent().replace("INTERLIS 2.4;", "INTERLIS 2.3;"));
                String exampleContent = Files.readString(MODELS_DIR.resolve("ExampleModel.ili"));
                Files.writeString(tempModelDir.resolve("ExampleModel.ili"),
                    exampleContent.replace("INTERLIS 2.4;", "INTERLIS 2.3;"));

                Settings settings = new Settings();
                settings.setValue("org.interlis2.validator.modelNames",
                    "Example;GroovyValidationRuntime;" + prepared.generatedModel().modelName());
                settings.setValue("org.interlis2.validator.ilidirs",
                    tempModelDir.toAbsolutePath().toString()
                        + ";%ITF_DIR;http://models.interlis.ch/;%JAR_DIR/ilimodels");

                GroovyValidationPreparer.contributeToSettings(settings, prepared);

                String xtfPath = DATA_DIR.resolve("Example-missing-title.xtf")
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
                    "Invalid data with missing title should fail. Messages: " + messages);

            } finally {
                try { Files.walk(tempModelDir).sorted(java.util.Comparator.reverseOrder())
                    .forEach(p -> { try { Files.deleteIfExists(p); } catch (Exception ignored) {} }); }
                catch (Exception ignored) {}
            }
        }
    }

    @Test
    void e2eMultipleRules() throws Exception {
        GroovyRuleCompiler compiler = new GroovyRuleCompiler();
        RuleCompilationResult compilation = compiler.compile(
            GROOVY_DIR.resolve("e2e-multi-rule.groovy"));

        assertTrue(compilation.success(),
            "Multi-rule compilation failed: " + compilation.diagnostics());
        RuleSet ruleSet = compilation.ruleSet().orElseThrow();
        assertEquals(2, ruleSet.rules().size());

        try (PreparedGroovyValidation prepared =
            GroovyValidationPreparer.prepare(ruleSet, List.of(MODELS_DIR))
        ) {
            Path tempModelDir = Files.createTempDirectory("groovy-phase5-");
            try {
                String runtimeModel = Files.readString(
                    Path.of("src/main/resources/ch/interlis/ilivalidatordesktop/validation/groovy/GroovyValidationRuntime.ili"));
                Files.writeString(tempModelDir.resolve("GroovyValidationRuntime.ili"),
                    runtimeModel.replace("INTERLIS 2.4;", "INTERLIS 2.3;"));
                Files.writeString(
                    tempModelDir.resolve(prepared.generatedModel().modelName() + ".ili"),
                    prepared.generatedModel().iliContent().replace("INTERLIS 2.4;", "INTERLIS 2.3;"));
                String exampleContent = Files.readString(MODELS_DIR.resolve("ExampleModel.ili"));
                Files.writeString(tempModelDir.resolve("ExampleModel.ili"),
                    exampleContent.replace("INTERLIS 2.4;", "INTERLIS 2.3;"));

                Settings settings = new Settings();
                settings.setValue("org.interlis2.validator.modelNames",
                    "Example;GroovyValidationRuntime;" + prepared.generatedModel().modelName());
                settings.setValue("org.interlis2.validator.ilidirs",
                    tempModelDir.toAbsolutePath().toString()
                        + ";%ITF_DIR;http://models.interlis.ch/;%JAR_DIR/ilimodels");

                GroovyValidationPreparer.contributeToSettings(settings, prepared);

                String xtfPath = DATA_DIR.resolve("Example-missing-title.xtf")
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
                    "Multi-rule validation with missing title should fail. Messages: " + messages);

            } finally {
                try { Files.walk(tempModelDir).sorted(java.util.Comparator.reverseOrder())
                    .forEach(p -> { try { Files.deleteIfExists(p); } catch (Exception ignored) {} }); }
                catch (Exception ignored) {}
            }
        }
    }
}

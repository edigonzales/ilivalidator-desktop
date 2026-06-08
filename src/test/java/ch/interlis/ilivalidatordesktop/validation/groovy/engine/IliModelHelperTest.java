package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleDefinition;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleId;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSeverity;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSource;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.TargetClass;
import ch.interlis.ilivalidatordesktop.validation.groovy.api.RulePredicate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IliModelHelperTest {

    private static final Path MODELS_DIR = Path.of(
        "src/test/resources/ch/interlis/ilivalidatordesktop/validation/groovy/models");

    private static final RulePredicate ALWAYS_TRUE = (self, ctx) -> true;

    private static RuleDefinition makeRule(
        String id, String message, RuleSeverity severity,
        List<String> targets, RulePredicate check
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
                return java.util.Optional.empty();
            }
            @Override public RulePredicate check() { return check; }
            @Override public RuleSource source() { return source; }
            @Override public java.util.Map<String, Object> metadata() {
                return java.util.Map.of();
            }
        };
    }

    @Test
    void compileExampleModel() throws Exception {
        Path exampleIli = MODELS_DIR.resolve("ExampleModel.ili");
        IliModelHelper.IliCompileResult result = IliModelHelper.compile(exampleIli, List.of(MODELS_DIR));

        assertTrue(result.ok(), "ExampleModel.ili should compile successfully: " + result.logOutput());
        assertNotNull(result.transferDescription());
    }

    @Test
    void compileCatalogModel() throws Exception {
        Path catalogIli = MODELS_DIR.resolve("CatalogModel.ili");
        IliModelHelper.IliCompileResult result = IliModelHelper.compile(catalogIli, List.of(MODELS_DIR));

        assertTrue(result.ok(), "CatalogModel.ili should compile successfully: " + result.logOutput());
        assertNotNull(result.transferDescription());
    }

    @Test
    void compileGeneratedModelWithExampleModel(@TempDir Path tempDir) throws Exception {
        Path exampleIli = MODELS_DIR.resolve("ExampleModel.ili");
        Files.copy(exampleIli, tempDir.resolve("ExampleModel.ili"));

        Path runtimeIli = copyRuntimeModel(tempDir);

        RuleSet ruleSet = new RuleSet(
            List.of(makeRule("title-present", "The title is required.",
                RuleSeverity.ERROR, List.of("Example.Topic.Dataset"), ALWAYS_TRUE)),
            List.of(Path.of("test.groovy"))
        );

        ValidationModelGenerator generator = new ValidationModelGenerator();
        GeneratedModelResult generated = generator.generate(ruleSet);

        Path generatedIli = tempDir.resolve(generated.modelName() + ".ili");
        Files.writeString(generatedIli, generated.iliContent());

        IliModelHelper.IliCompileResult result = IliModelHelper.compileFile(
            generatedIli, List.of(tempDir));

        assertTrue(result.ok(),
            "Generated model should compile successfully:\n" + result.logOutput()
            + "\nGenerated ILI:\n" + generated.iliContent());
        assertNotNull(result.transferDescription());

        var elem = result.transferDescription().getElement("Example.Topic.Dataset");
        assertNotNull(elem, "TransferDescription should contain Example.Topic.Dataset");
    }

    @Test
    void compileGeneratedModelWithCatalogModel(@TempDir Path tempDir) throws Exception {
        Path catalogIli = MODELS_DIR.resolve("CatalogModel.ili");
        Files.copy(catalogIli, tempDir.resolve("CatalogModel.ili"));

        copyRuntimeModel(tempDir);

        RuleSet ruleSet = new RuleSet(
            List.of(makeRule("identifier-present", "Identifier is required.",
                RuleSeverity.ERROR,
                List.of("Catalog.Topic.Dataset", "Catalog.Topic.DatasetSeries"),
                ALWAYS_TRUE)),
            List.of(Path.of("test.groovy"))
        );

        ValidationModelGenerator generator = new ValidationModelGenerator();
        GeneratedModelResult generated = generator.generate(ruleSet);

        Path generatedIli = tempDir.resolve(generated.modelName() + ".ili");
        Files.writeString(generatedIli, generated.iliContent());

        IliModelHelper.IliCompileResult result = IliModelHelper.compileFile(
            generatedIli, List.of(tempDir));

        assertTrue(result.ok(),
            "Generated model for Catalog should compile successfully:\n" + result.logOutput());
        assertNotNull(result.transferDescription());
    }

    @Test
    void compileWithInvalidTargetClass(@TempDir Path tempDir) throws Exception {
        Path exampleIli = MODELS_DIR.resolve("ExampleModel.ili");
        Files.copy(exampleIli, tempDir.resolve("ExampleModel.ili"));
        copyRuntimeModel(tempDir);

        RuleSet ruleSet = new RuleSet(
            List.of(makeRule("bad-target", "Msg.",
                RuleSeverity.ERROR,
                List.of("Example.Topic.NonExistentClass"), ALWAYS_TRUE)),
            List.of(Path.of("test.groovy"))
        );

        ValidationModelGenerator generator = new ValidationModelGenerator();
        GeneratedModelResult generated = generator.generate(ruleSet);

        Path generatedIli = tempDir.resolve(generated.modelName() + ".ili");
        Files.writeString(generatedIli, generated.iliContent());

        IliModelHelper.IliCompileResult result = IliModelHelper.compileFile(
            generatedIli, List.of(tempDir));

        assertFalse(result.ok(),
            "Model with invalid target class should NOT compile: " + generated.modelName());
    }

    @Test
    void compileNonExistentFile() throws Exception {
        Path nonExistent = Path.of("/tmp/non-existent-xyz.ili");
        IliModelHelper.IliCompileResult result = IliModelHelper.compile(nonExistent);

        assertFalse(result.ok());
        assertTrue(result.logOutput().contains("not found"));
    }

    @Test
    void compileInvalidIliContent() throws Exception {
        IliModelHelper.IliCompileResult result = IliModelHelper.compile(
            "THIS IS NOT VALID ILI", List.of());

        assertFalse(result.ok());
    }

    @Test
    void generatedModelHasValidStructure(@TempDir Path tempDir) throws Exception {
        Path exampleIli = MODELS_DIR.resolve("ExampleModel.ili");
        Files.copy(exampleIli, tempDir.resolve("ExampleModel.ili"));
        copyRuntimeModel(tempDir);

        RuleSet ruleSet = new RuleSet(
            List.of(makeRule("title-present", "The title is required.",
                RuleSeverity.ERROR, List.of("Example.Topic.Dataset"), ALWAYS_TRUE)),
            List.of(Path.of("test.groovy"))
        );

        ValidationModelGenerator generator = new ValidationModelGenerator();
        GeneratedModelResult generated = generator.generate(ruleSet);

        Path generatedIli = tempDir.resolve(generated.modelName() + ".ili");
        Files.writeString(generatedIli, generated.iliContent());

        IliModelHelper.IliCompileResult result = IliModelHelper.compileFile(
            generatedIli, List.of(tempDir));

        assertTrue(result.ok(), "Generated model should compile with ili2c");
        assertNotNull(result.transferDescription());

        var element = result.transferDescription().getElement("Example.Topic.Dataset");
        assertNotNull(element, "Should resolve the Example.Topic.Dataset class");
    }

    @Test
    void multipleRulesCompileTogether(@TempDir Path tempDir) throws Exception {
        Path exampleIli = MODELS_DIR.resolve("ExampleModel.ili");
        Files.copy(exampleIli, tempDir.resolve("ExampleModel.ili"));
        copyRuntimeModel(tempDir);

        RuleSet ruleSet = new RuleSet(
            List.of(
                makeRule("title-present", "Title required.",
                    RuleSeverity.ERROR, List.of("Example.Topic.Dataset"), ALWAYS_TRUE),
                makeRule("description-present", "Description required.",
                    RuleSeverity.ERROR, List.of("Example.Topic.Dataset"), ALWAYS_TRUE)
            ),
            List.of(Path.of("test.groovy"))
        );

        ValidationModelGenerator generator = new ValidationModelGenerator();
        GeneratedModelResult generated = generator.generate(ruleSet);

        Path generatedIli = tempDir.resolve(generated.modelName() + ".ili");
        Files.writeString(generatedIli, generated.iliContent());

        IliModelHelper.IliCompileResult result = IliModelHelper.compileFile(
            generatedIli, List.of(tempDir));

        assertTrue(result.ok(),
            "Generated model with multiple rules should compile:\n" + result.logOutput());
    }

    private static Path copyRuntimeModel(Path tempDir) throws Exception {
        Path runtimeIli = tempDir.resolve("GroovyValidationRuntime.ili");
        try (InputStream in = IliModelHelperTest.class.getResourceAsStream(
            "/ch/interlis/ilivalidatordesktop/validation/groovy/GroovyValidationRuntime.ili")) {
            if (in == null) {
                throw new RuntimeException("GroovyValidationRuntime.ili not found on classpath");
            }
            Files.copy(in, runtimeIli);
        }
        return runtimeIli;
    }
}

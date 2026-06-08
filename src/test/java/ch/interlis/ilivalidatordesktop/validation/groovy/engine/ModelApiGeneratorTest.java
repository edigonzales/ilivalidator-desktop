package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.ili2c.metamodel.TransferDescription;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ModelApiGeneratorTest {

    private static final Path MODELS_DIR = Path.of(
        "src/test/resources/ch/interlis/ilivalidatordesktop/validation/groovy/models");

    @Test
    void generateFromExampleModel(@TempDir Path tempDir) throws Exception {
        Path iliFile = MODELS_DIR.resolve("ExampleModel.ili");
        IliModelHelper.IliCompileResult compileResult =
            IliModelHelper.compile(iliFile, List.of(MODELS_DIR));

        assertTrue(compileResult.ok(), "ExampleModel.ili should compile: " + compileResult.logOutput());
        TransferDescription td = compileResult.transferDescription();
        assertNotNull(td);

        ModelApiGenerator.GeneratorResult genResult =
            ModelApiGenerator.generate(td, tempDir);

        assertNotNull(genResult);
        assertEquals(0, genResult.warnings().size(),
            "Should have no warnings: " + genResult.warnings());

        List<Path> files = genResult.generatedFiles();
        assertTrue(files.size() >= 2, "Should generate at least 2 files (constants + 1 wrapper)");

        Path constantsFile = tempDir.resolve("generated/ExampleModel.groovy");
        assertTrue(Files.exists(constantsFile),
            "Should generate constants file at " + constantsFile);

        String constantsContent = Files.readString(constantsFile);
        assertTrue(constantsContent.contains("class ExampleModel"),
            "Constants file should contain model class");
        assertTrue(constantsContent.contains("DatasetObject"),
            "Constants should reference DatasetObject wrapper");
        assertTrue(constantsContent.contains("IliClassRef"),
            "Constants should import IliClassRef");
        assertTrue(constantsContent.contains("Example.Topic.Dataset"),
            "Constants should contain scoped class name");

        Path wrapperFile = tempDir.resolve("generated/Example/Topic/DatasetObject.groovy");
        assertTrue(Files.exists(wrapperFile),
            "Should generate wrapper file at " + wrapperFile);

        String wrapperContent = Files.readString(wrapperFile);
        assertTrue(wrapperContent.contains("class DatasetObject"),
            "Wrapper should contain class definition");
        assertTrue(wrapperContent.contains("implements IliObject"),
            "Wrapper should implement IliObject");
        assertTrue(wrapperContent.contains("getTitle()"),
            "Wrapper should have getTitle() accessor");
        assertTrue(wrapperContent.contains("getDescription()"),
            "Wrapper should have getDescription() accessor");
        assertTrue(wrapperContent.contains("getIdentifier()"),
            "Wrapper should have getIdentifier() accessor");
        assertTrue(wrapperContent.contains("getPublicationDate()"),
            "Wrapper should have getPublicationDate() accessor");
        assertTrue(wrapperContent.contains("getStatus()"),
            "Wrapper should have getStatus() accessor");
        assertTrue(wrapperContent.contains("delegate.text('title')"),
            "Title accessor should delegate to delegate.text()");
        assertTrue(wrapperContent.contains("delegate.enumValue('status')"),
            "Status accessor should delegate to delegate.enumValue()");
    }

    @Test
    void generateFromCatalogModel(@TempDir Path tempDir) throws Exception {
        Path iliFile = MODELS_DIR.resolve("CatalogModel.ili");
        IliModelHelper.IliCompileResult compileResult =
            IliModelHelper.compile(iliFile, List.of(MODELS_DIR));

        assertTrue(compileResult.ok(), "CatalogModel.ili should compile: " + compileResult.logOutput());
        TransferDescription td = compileResult.transferDescription();
        assertNotNull(td);

        ModelApiGenerator.GeneratorResult genResult =
            ModelApiGenerator.generate(td, tempDir);

        assertNotNull(genResult);
        List<Path> files = genResult.generatedFiles();
        assertTrue(files.size() >= 4,
            "Should generate at least 4 files (constants + 3 wrappers): " + files.size());

        Path constantsFile = tempDir.resolve("generated/CatalogModel.groovy");
        assertTrue(Files.exists(constantsFile));

        String constantsContent = Files.readString(constantsFile);
        assertTrue(constantsContent.contains("DatasetObject"),
            "Constants should contain DatasetObject");
        assertTrue(constantsContent.contains("DatasetSeriesObject"),
            "Constants should contain DatasetSeriesObject");
        assertTrue(constantsContent.contains("DatasetIssueObject"),
            "Constants should contain DatasetIssueObject");

        assertTrue(Files.exists(
            tempDir.resolve("generated/Catalog/Topic/DatasetObject.groovy")));
        assertTrue(Files.exists(
            tempDir.resolve("generated/Catalog/Topic/DatasetSeriesObject.groovy")));
        assertTrue(Files.exists(
            tempDir.resolve("generated/Catalog/Topic/DatasetIssueObject.groovy")));
    }

    @Test
    void allWrappersDelegateIliObjectMethods(@TempDir Path tempDir) throws Exception {
        Path iliFile = MODELS_DIR.resolve("ExampleModel.ili");
        IliModelHelper.IliCompileResult compileResult =
            IliModelHelper.compile(iliFile, List.of(MODELS_DIR));

        assertTrue(compileResult.ok());
        TransferDescription td = compileResult.transferDescription();

        ModelApiGenerator.GeneratorResult genResult =
            ModelApiGenerator.generate(td, tempDir);

        Path wrapperFile = tempDir.resolve("generated/Example/Topic/DatasetObject.groovy");
        String content = Files.readString(wrapperFile);

        assertTrue(content.contains("String tid()"),
            "Should delegate tid()");
        assertTrue(content.contains("String objectTag()"),
            "Should delegate objectTag()");
        assertTrue(content.contains("boolean isDefined(String attribute)"),
            "Should delegate isDefined()");
        assertTrue(content.contains("String text(String attribute)"),
            "Should delegate text()");
        assertTrue(content.contains("BigDecimal number(String attribute)"),
            "Should delegate number()");
        assertTrue(content.contains("Boolean bool(String attribute)"),
            "Should delegate bool()");
        assertTrue(content.contains("String enumValue(String attribute)"),
            "Should delegate enumValue()");
        assertTrue(content.contains("LocalDate date(String attribute)"),
            "Should delegate date()");
        assertTrue(content.contains("LocalDateTime dateTime(String attribute)"),
            "Should delegate dateTime()");
        assertTrue(content.contains("IliObject struct(String attribute)"),
            "Should delegate struct()");
        assertTrue(content.contains("List<IliObject> structures(String attribute)"),
            "Should delegate structures()");
        assertTrue(content.contains("IliReference reference(String roleOrAttribute)"),
            "Should delegate reference()");
        assertTrue(content.contains("Object raw(String attribute)"),
            "Should delegate raw()");
        assertTrue(content.contains("ch.interlis.iom.IomObject unwrap()"),
            "Should delegate unwrap()");
    }

    @Test
    void nullTransferDescriptionThrows() {
        assertThrows(IllegalArgumentException.class, () ->
            ModelApiGenerator.generate(null, Path.of("/tmp")));
    }

    @Test
    void nullOutputDirThrows(@TempDir Path tempDir) throws Exception {
        Path iliFile = MODELS_DIR.resolve("ExampleModel.ili");
        IliModelHelper.IliCompileResult compileResult =
            IliModelHelper.compile(iliFile, List.of(MODELS_DIR));

        assertTrue(compileResult.ok());
        TransferDescription td = compileResult.transferDescription();

        assertThrows(IllegalArgumentException.class, () ->
            ModelApiGenerator.generate(td, null));
    }

    @Test
    void secondGenerationOverwritesFiles(@TempDir Path tempDir) throws Exception {
        Path iliFile = MODELS_DIR.resolve("ExampleModel.ili");
        IliModelHelper.IliCompileResult compileResult =
            IliModelHelper.compile(iliFile, List.of(MODELS_DIR));

        assertTrue(compileResult.ok());
        TransferDescription td = compileResult.transferDescription();

        ModelApiGenerator.generate(td, tempDir);

        Path wrapperFile = tempDir.resolve("generated/Example/Topic/DatasetObject.groovy");
        long firstModTime = Files.getLastModifiedTime(wrapperFile).toMillis();

        Thread.sleep(10);

        ModelApiGenerator.generate(td, tempDir);
        long secondModTime = Files.getLastModifiedTime(wrapperFile).toMillis();

        assertTrue(secondModTime > firstModTime,
            "Second generation should overwrite files");
    }
}

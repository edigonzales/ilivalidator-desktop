package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProjectTemplateGeneratorTest {

    @Test
    void createProject(@TempDir Path tempDir) throws Exception {
        String projectName = "test-rules-project";
        List<Path> files = ProjectTemplateGenerator.createProject(tempDir, projectName);

        assertNotNull(files);
        assertTrue(files.size() >= 4, "Should create at least 4 files");

        Path projectRoot = tempDir.resolve(projectName);
        assertTrue(Files.isDirectory(projectRoot));
        assertTrue(Files.isRegularFile(projectRoot.resolve("build.gradle")));
        assertTrue(Files.isRegularFile(projectRoot.resolve("settings.gradle")));
        assertTrue(Files.isRegularFile(
            projectRoot.resolve("src/main/groovy/rules/MyRules.groovy")));
        assertTrue(Files.isRegularFile(
            projectRoot.resolve("src/test/groovy/rules/MyRulesTest.groovy")));
    }

    @Test
    void buildGradleHasCorrectProjectName(@TempDir Path tempDir) throws Exception {
        String projectName = "my-special-project";
        ProjectTemplateGenerator.createProject(tempDir, projectName);

        Path buildGradle = tempDir.resolve(projectName).resolve("build.gradle");
        String content = Files.readString(buildGradle);

        assertFalse(content.contains("{{projectName}}"),
            "Placeholder {{projectName}} should be replaced");
        assertFalse(content.contains("{{projectGroup}}"),
            "Placeholder {{projectGroup}} should be replaced");
    }

    @Test
    void settingsGradleHasCorrectRootName(@TempDir Path tempDir) throws Exception {
        String projectName = "custom-name";
        ProjectTemplateGenerator.createProject(tempDir, projectName);

        Path settingsGradle = tempDir.resolve(projectName).resolve("settings.gradle");
        String content = Files.readString(settingsGradle);

        assertTrue(content.contains("custom-name"),
            "settings.gradle should contain project name");
        assertFalse(content.contains("{{projectName}}"),
            "Placeholder {{projectName}} should be replaced");
    }

    @Test
    void ruleFileContainsExampleRule(@TempDir Path tempDir) throws Exception {
        String projectName = "test-project";
        ProjectTemplateGenerator.createProject(tempDir, projectName);

        Path ruleFile = tempDir.resolve(projectName)
            .resolve("src/main/groovy/rules/MyRules.groovy");
        String content = Files.readString(ruleFile);

        assertTrue(content.contains("rules {"),
            "Should contain DSL rules block");
        assertTrue(content.contains("mandatory('title-present')"),
            "Should contain example rule");
        assertTrue(content.contains("check"),
            "Should contain check closure");
    }

    @Test
    void nullTargetDirThrows() {
        assertThrows(IllegalArgumentException.class, () ->
            ProjectTemplateGenerator.createProject(null, "project"));
    }

    @Test
    void blankProjectNameThrows(@TempDir Path tempDir) {
        assertThrows(IllegalArgumentException.class, () ->
            ProjectTemplateGenerator.createProject(tempDir, ""));
        assertThrows(IllegalArgumentException.class, () ->
            ProjectTemplateGenerator.createProject(tempDir, "   "));
    }

    @Test
    void existingDirectoryThrows(@TempDir Path tempDir) throws Exception {
        String projectName = "existing";
        Path projectDir = tempDir.resolve(projectName);
        Files.createDirectory(projectDir);

        assertThrows(java.io.IOException.class, () ->
            ProjectTemplateGenerator.createProject(tempDir, projectName));
    }
}

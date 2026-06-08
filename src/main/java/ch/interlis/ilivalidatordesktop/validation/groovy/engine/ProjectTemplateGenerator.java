package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ProjectTemplateGenerator {

    private static final String TEMPLATE_DIR = "/templates/rule-project/";

    private ProjectTemplateGenerator() {
    }

    public static List<Path> createProject(Path targetDir, String projectName)
        throws IOException {

        if (targetDir == null) {
            throw new IllegalArgumentException("targetDir must not be null");
        }
        if (projectName == null || projectName.isBlank()) {
            throw new IllegalArgumentException("projectName must not be null or blank");
        }

        Path projectRoot = targetDir.resolve(projectName);
        if (Files.exists(projectRoot)) {
            throw new IOException("Directory already exists: " + projectRoot);
        }

        Map<String, String> replacements = Map.of(
            "{{projectName}}", projectName,
            "{{projectGroup}}", "ch.example"
        );

        List<Path> createdFiles = new ArrayList<>();

        String[] templateFiles = {
            "build.gradle",
            "settings.gradle",
            "src/main/groovy/rules/MyRules.groovy",
            "src/test/groovy/rules/MyRulesTest.groovy"
        };

        for (String relativePath : templateFiles) {
            String resourcePath = TEMPLATE_DIR + relativePath;
            InputStream is = ProjectTemplateGenerator.class.getResourceAsStream(resourcePath);
            if (is == null) {
                throw new IOException("Template resource not found: " + resourcePath);
            }

            String content;
            try (is) {
                content = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }

            for (Map.Entry<String, String> entry : replacements.entrySet()) {
                content = content.replace(entry.getKey(), entry.getValue());
            }

            Path targetFile = projectRoot.resolve(relativePath);
            Files.createDirectories(targetFile.getParent());
            Files.writeString(targetFile, content, StandardCharsets.UTF_8);
            createdFiles.add(targetFile);
        }

        return createdFiles;
    }
}

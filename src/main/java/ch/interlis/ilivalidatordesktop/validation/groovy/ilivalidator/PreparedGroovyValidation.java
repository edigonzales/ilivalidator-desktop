package ch.interlis.ilivalidatordesktop.validation.groovy.ilivalidator;

import ch.interlis.ilivalidatordesktop.validation.groovy.engine.GeneratedModelResult;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleRegistry;

import java.nio.file.Path;
import java.util.List;

public record PreparedGroovyValidation(
    GeneratedModelResult generatedModel,
    RuleRegistry ruleRegistry,
    Path tempModelDir,
    List<Path> additionalModelDirectories,
    List<String> additionalModelNames
) implements AutoCloseable {

    public PreparedGroovyValidation {
        if (generatedModel == null) {
            throw new IllegalArgumentException("generatedModel must not be null");
        }
        if (ruleRegistry == null) {
            throw new IllegalArgumentException("ruleRegistry must not be null");
        }
    }

    @Override
    public void close() {
        if (tempModelDir != null) {
            try {
                java.nio.file.Files.walk(tempModelDir)
                    .sorted(java.util.Comparator.reverseOrder())
                    .forEach(p -> {
                        try {
                            java.nio.file.Files.deleteIfExists(p);
                        } catch (Exception ignored) {
                        }
                    });
            } catch (Exception ignored) {
            }
        }
    }
}

package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import java.util.List;

public record GeneratedModelResult(
    String modelName,
    String iliContent,
    String contentHash,
    List<String> imports,
    List<String> warnings
) {

    public GeneratedModelResult {
        if (modelName == null || modelName.isBlank()) {
            throw new IllegalArgumentException("modelName must not be null or blank");
        }
        if (iliContent == null || iliContent.isBlank()) {
            throw new IllegalArgumentException("iliContent must not be null or blank");
        }
        imports = List.copyOf(imports);
        warnings = List.copyOf(warnings);
    }

    public boolean hasWarnings() {
        return !warnings.isEmpty();
    }
}

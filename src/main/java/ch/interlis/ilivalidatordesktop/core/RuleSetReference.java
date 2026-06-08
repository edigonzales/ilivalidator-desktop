package ch.interlis.ilivalidatordesktop.core;

import java.nio.file.Path;
import java.util.Objects;

public record RuleSetReference(Path path, boolean enabled) {
    public RuleSetReference {
        Objects.requireNonNull(path, "path must not be null");
    }

    public RuleSetReference withEnabled(boolean enabled) {
        return new RuleSetReference(path, enabled);
    }
}

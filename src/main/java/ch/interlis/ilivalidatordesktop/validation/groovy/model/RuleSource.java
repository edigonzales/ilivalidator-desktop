package ch.interlis.ilivalidatordesktop.validation.groovy.model;

import java.nio.file.Path;

public record RuleSource(
    Path file,
    int line,
    int column
) {

    public RuleSource {
        if (file == null) {
            throw new IllegalArgumentException("file must not be null");
        }
        if (line < 0) {
            throw new IllegalArgumentException("line must not be negative");
        }
        if (column < 0) {
            throw new IllegalArgumentException("column must not be negative");
        }
    }

    public static RuleSource unknown(Path file) {
        return new RuleSource(file, 0, 0);
    }

    @Override
    public String toString() {
        if (line == 0) {
            return file.toString();
        }
        if (column == 0) {
            return file + ":" + line;
        }
        return file + ":" + line + ":" + column;
    }
}

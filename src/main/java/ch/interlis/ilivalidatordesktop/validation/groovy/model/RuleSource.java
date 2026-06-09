package ch.interlis.ilivalidatordesktop.validation.groovy.model;

import java.nio.file.Path;

/**
 * The origin of a rule in a Groovy source file.
 *
 * <p>Captures the file, line, and column where a rule was defined.
 * Used for error reporting and diagnostics to point the user to the
 * exact location in the rule file.
 *
 * <p>If the exact line/column cannot be determined during DSL evaluation,
 * use {@link #unknown(Path)} to record at least the source file.
 */
public record RuleSource(
    Path file,
    int line,
    int column
) {

    /**
     * Creates a RuleSource.
     *
     * @param file   the Groovy source file (must not be null)
     * @param line   1-based line number (0 = unknown)
     * @param column 1-based column number (0 = unknown)
     * @throws IllegalArgumentException if file is null, or line/column are negative
     */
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

    /**
     * Creates a RuleSource with only the file known.
     * Line and column are set to 0 to indicate unknown position.
     */
    public static RuleSource unknown(Path file) {
        return new RuleSource(file, 0, 0);
    }

    /**
     * Returns a human-readable location string.
     *
     * <p>Examples:
     * <ul>
     *   <li>{@code /path/to/rules.groovy} (line and column unknown)</li>
     *   <li>{@code /path/to/rules.groovy:18} (line known)</li>
     *   <li>{@code /path/to/rules.groovy:18:5} (line and column known)</li>
     * </ul>
     */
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

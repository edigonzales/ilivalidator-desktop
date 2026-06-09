package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleId;

import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * The result of compiling one or more Groovy rule files.
 *
 * <p>On success ({@code success == true}), the {@link #ruleSet()} is present
 * and {@link #diagnostics()} is empty. On failure, diagnostics explain the
 * errors and ruleSet is empty.
 *
 * <p>Diagnostics may still be non-empty on success if warnings were generated
 * (e.g. deprecated constructs).
 */
public record RuleCompilationResult(
    boolean success,
    Optional<RuleSet> ruleSet,
    List<Diagnostic> diagnostics
) {

    public RuleCompilationResult {
        diagnostics = Collections.unmodifiableList(List.copyOf(diagnostics));
    }

    /**
     * Creates a successful result with the compiled rule set.
     */
    public static RuleCompilationResult success(RuleSet ruleSet) {
        return new RuleCompilationResult(true, Optional.of(ruleSet), List.of());
    }

    /**
     * Creates a failure result with multiple diagnostics.
     */
    public static RuleCompilationResult failure(List<Diagnostic> diagnostics) {
        return new RuleCompilationResult(false, Optional.empty(), diagnostics);
    }

    /**
     * Creates a failure result with a single diagnostic.
     */
    public static RuleCompilationResult failure(Diagnostic diagnostic) {
        return new RuleCompilationResult(false, Optional.empty(), List.of(diagnostic));
    }

    /**
     * A single compilation diagnostic: an error, warning, or info message
     * with optional source location and rule reference.
     */
    public record Diagnostic(
        DiagnosticSeverity severity,
        String code,
        String message,
        Optional<Path> file,
        OptionalInt line,
        OptionalInt column,
        Optional<RuleId> ruleId
    ) {

        /**
         * Creates a diagnostic with required message.
         *
         * @throws IllegalArgumentException if message is null or blank
         */
        public Diagnostic {
            if (message == null || message.isBlank()) {
                throw new IllegalArgumentException("message must not be null or blank");
            }
        }

        /**
         * Creates an error diagnostic with optional file and line.
         */
        public static Diagnostic error(String message, Path file, int line) {
            return new Diagnostic(
                DiagnosticSeverity.ERROR, null, message,
                Optional.ofNullable(file),
                line > 0 ? OptionalInt.of(line) : OptionalInt.empty(),
                OptionalInt.empty(),
                Optional.empty());
        }

        /**
         * Creates an error diagnostic with an error code.
         */
        public static Diagnostic error(String code, String message, Path file, int line) {
            return new Diagnostic(
                DiagnosticSeverity.ERROR, code, message,
                Optional.ofNullable(file),
                line > 0 ? OptionalInt.of(line) : OptionalInt.empty(),
                OptionalInt.empty(),
                Optional.empty());
        }

        /**
         * Returns a human-readable string with file:line, severity, code, and message.
         *
         * <p>Example: {@code /path/to/rules.groovy:18: ERROR: [SYNTAX_ERROR] unexpected token}
         */
        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            if (file.isPresent()) {
                sb.append(file.get());
                if (line.isPresent()) {
                    sb.append(':').append(line.getAsInt());
                }
                sb.append(": ");
            }
            sb.append(severity).append(": ");
            if (code != null) {
                sb.append('[').append(code).append("] ");
            }
            sb.append(message);
            return sb.toString();
        }
    }

    /**
     * Severity of a compilation diagnostic.
     */
    public enum DiagnosticSeverity {
        ERROR,
        WARNING,
        INFO
    }

    /**
     * Returns {@code true} if any diagnostic has {@link DiagnosticSeverity#ERROR} severity.
     */
    public boolean hasErrors() {
        return diagnostics.stream()
            .anyMatch(d -> d.severity == DiagnosticSeverity.ERROR);
    }
}

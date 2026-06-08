package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleId;

import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

public record RuleCompilationResult(
    boolean success,
    Optional<RuleSet> ruleSet,
    List<Diagnostic> diagnostics
) {

    public RuleCompilationResult {
        diagnostics = Collections.unmodifiableList(List.copyOf(diagnostics));
    }

    public static RuleCompilationResult success(RuleSet ruleSet) {
        return new RuleCompilationResult(true, Optional.of(ruleSet), List.of());
    }

    public static RuleCompilationResult failure(List<Diagnostic> diagnostics) {
        return new RuleCompilationResult(false, Optional.empty(), diagnostics);
    }

    public static RuleCompilationResult failure(Diagnostic diagnostic) {
        return new RuleCompilationResult(false, Optional.empty(), List.of(diagnostic));
    }

    public record Diagnostic(
        DiagnosticSeverity severity,
        String code,
        String message,
        Optional<Path> file,
        OptionalInt line,
        OptionalInt column,
        Optional<RuleId> ruleId
    ) {

        public Diagnostic {
            if (message == null || message.isBlank()) {
                throw new IllegalArgumentException("message must not be null or blank");
            }
        }

        public static Diagnostic error(String message, Path file, int line) {
            return new Diagnostic(
                DiagnosticSeverity.ERROR, null, message,
                Optional.ofNullable(file),
                line > 0 ? OptionalInt.of(line) : OptionalInt.empty(),
                OptionalInt.empty(),
                Optional.empty());
        }

        public static Diagnostic error(String code, String message, Path file, int line) {
            return new Diagnostic(
                DiagnosticSeverity.ERROR, code, message,
                Optional.ofNullable(file),
                line > 0 ? OptionalInt.of(line) : OptionalInt.empty(),
                OptionalInt.empty(),
                Optional.empty());
        }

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

    public enum DiagnosticSeverity {
        ERROR,
        WARNING,
        INFO
    }

    public boolean hasErrors() {
        return diagnostics.stream()
            .anyMatch(d -> d.severity == DiagnosticSeverity.ERROR);
    }
}

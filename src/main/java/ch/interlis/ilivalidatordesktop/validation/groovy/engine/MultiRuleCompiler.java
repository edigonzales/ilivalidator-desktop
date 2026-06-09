package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleDefinition;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Compiles multiple Groovy rule files into a single merged {@link RuleSet}.
 *
 * <p>Uses a single {@link GroovyRuleCompiler} instance for all files.
 * Compiles each file independently and merges the results. Validates that
 * no duplicate rule IDs exist across different files, producing diagnostics
 * for cross-file conflicts.
 *
 * <p>The GroovyClassLoader is closed immediately after compilation (the loaded
 * classes remain accessible through the returned {@link RuleSet}).
 */
public final class MultiRuleCompiler {

    /**
     * The result of compiling multiple files: a merged rule set, all diagnostics,
     * and per-file individual results.
     */
    public record MultiCompilationResult(
        RuleSet mergedRuleSet,
        List<RuleCompilationResult.Diagnostic> allDiagnostics,
        Map<Path, RuleCompilationResult> perFileResults
    ) {
        public MultiCompilationResult {
            if (mergedRuleSet == null) {
                mergedRuleSet = new RuleSet(List.of(), List.of());
            }
            if (allDiagnostics == null) allDiagnostics = List.of();
            perFileResults = Collections.unmodifiableMap(
                Map.copyOf(perFileResults != null ? perFileResults : Map.of()));
        }

        /**
         * Returns {@code true} if any diagnostic is an error.
         */
        public boolean hasErrors() {
            return allDiagnostics.stream()
                .anyMatch(d -> d.severity() == RuleCompilationResult.DiagnosticSeverity.ERROR);
        }

        /**
         * Returns {@code true} if the merged rule set contains at least one rule.
         */
        public boolean hasAnyRules() {
            return !mergedRuleSet.isEmpty();
        }
    }

    /**
     * Compiles multiple rule files.
     *
     * @param files the list of Groovy rule file paths (may be empty)
     * @return the merged result; for empty input, returns an empty rule set with no diagnostics
     */
    public MultiCompilationResult compile(List<Path> files) {
        if (files == null || files.isEmpty()) {
            return new MultiCompilationResult(
                new RuleSet(List.of(), List.of()),
                List.of(),
                Map.of());
        }

        GroovyRuleCompiler compiler = new GroovyRuleCompiler();
        try {
            List<RuleCompilationResult> results = new ArrayList<>();
            for (Path file : files) {
                results.add(compiler.compile(file));
            }

            List<RuleDefinition> allRules = new ArrayList<>();
            List<Path> allSources = new ArrayList<>();
            List<RuleCompilationResult.Diagnostic> allDiags = new ArrayList<>();
            Map<Path, RuleCompilationResult> perFile = new LinkedHashMap<>();

            for (RuleCompilationResult result : results) {
                result.ruleSet().ifPresent(rs -> {
                    allRules.addAll(rs.rules());
                    allSources.addAll(rs.sourceFiles());
                });
                allDiags.addAll(result.diagnostics());
                result.ruleSet().ifPresentOrElse(
                    rs -> perFile.put(rs.sourceFiles().isEmpty() ? null : rs.sourceFiles().get(0), result),
                    () -> {
                         // Get path from diagnostics
                        result.diagnostics().stream()
                            .flatMap(d -> d.file().stream())
                            .findFirst()
                            .ifPresent(path -> perFile.put(path, result));
                    }
                );
            }

            // Check for duplicate rule IDs across files
            List<RuleCompilationResult.Diagnostic> dupDiags = checkDuplicateIds(allRules, perFile);
            allDiags.addAll(dupDiags);

            RuleSet mergedRuleSet;
            if (allDiags.isEmpty()) {
                mergedRuleSet = new RuleSet(allRules, allSources);
            } else {
                try {
                    mergedRuleSet = new RuleSet(allRules, allSources);
                } catch (IllegalArgumentException e) {
                    allDiags.add(RuleCompilationResult.Diagnostic.error(
                        "DUPLICATE_ID",
                        e.getMessage(),
                        null, 0));
                    mergedRuleSet = new RuleSet(List.of(), List.of());
                }
            }

            return new MultiCompilationResult(mergedRuleSet, allDiags, perFile);
        } finally {
            compiler.close();
        }
    }

    private List<RuleCompilationResult.Diagnostic> checkDuplicateIds(
        List<RuleDefinition> allRules,
        Map<Path, RuleCompilationResult> perFile) {

        List<RuleCompilationResult.Diagnostic> diags = new ArrayList<>();
        Map<String, RuleDefinition> seenIds = new LinkedHashMap<>();

        for (RuleDefinition rule : allRules) {
            String id = rule.id().value();
            RuleDefinition existing = seenIds.get(id);
            if (existing != null) {
                diags.add(RuleCompilationResult.Diagnostic.error(
                    "DUPLICATE_ID",
                    "Duplicate rule id '" + id + "' across files: "
                        + rule.source().file() + " and " + existing.source().file(),
                    rule.source().file(),
                    0));
            } else {
                seenIds.put(id, rule);
            }
        }

        return diags;
    }
}

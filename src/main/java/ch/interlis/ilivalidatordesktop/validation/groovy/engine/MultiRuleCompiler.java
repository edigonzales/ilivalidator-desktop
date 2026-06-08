package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleDefinition;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class MultiRuleCompiler {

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

        public boolean hasErrors() {
            return allDiagnostics.stream()
                .anyMatch(d -> d.severity() == RuleCompilationResult.DiagnosticSeverity.ERROR);
        }

        public boolean hasAnyRules() {
            return !mergedRuleSet.isEmpty();
        }
    }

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

package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleDefinition;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSeverity;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.TargetClass;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ValidationModelGenerator {

    public static final String RUNTIME_MODEL_NAME = "GroovyValidationRuntime";
    static final String MODEL_PREFIX = "GeneratedGroovyValidation_";
    static final String MODEL_AT = "https://example.org/ilivalidator-desktop";

    public GeneratedModelResult generate(RuleSet ruleSet) {
        return generate(ruleSet, null);
    }

    public GeneratedModelResult generate(
        RuleSet ruleSet,
        ch.interlis.ili2c.metamodel.TransferDescription transferDescription
    ) {
        if (ruleSet == null || ruleSet.rules().isEmpty()) {
            throw new IllegalArgumentException("ruleSet must not be null or empty");
        }

        String contentHash = ruleSet.contentHash();
        String shortHash = contentHash.length() > 8
            ? contentHash.substring(0, 8).toUpperCase()
            : contentHash.toUpperCase();
        String modelName = MODEL_PREFIX + shortHash;

        Map<String, Set<String>> ruleTargetClasses = new LinkedHashMap<>();
        List<String> warnings = new ArrayList<>();
        Set<String> importModels = new LinkedHashSet<>();
        List<RuleDefinition> rules = ruleSet.rules();

        for (RuleDefinition rule : rules) {
            for (TargetClass target : rule.targets()) {
                ParsedName parsed = parseScopedName(target.scopedName());

                if (transferDescription != null) {
                    try {
                        var elem = transferDescription.getElement(target.scopedName());
                        if (elem == null) {
                            warnings.add("Target class not found: " + target.scopedName());
                        }
                    } catch (Exception e) {
                        warnings.add("Target class not found: " + target.scopedName());
                    }
                }

                importModels.add(parsed.model());
                String topicKey = parsed.model() + "." + parsed.topic();
                ruleTargetClasses
                    .computeIfAbsent(topicKey, k -> new LinkedHashSet<>())
                    .add(parsed.className());
            }
        }

        importModels.add(RUNTIME_MODEL_NAME);

        StringBuilder ili = new StringBuilder();
        ili.append("INTERLIS 2.4;\n\n");
        ili.append("CONTRACTED MODEL ").append(modelName).append("\n");
        ili.append("  AT \"").append(MODEL_AT).append("\"\n");
        ili.append("  VERSION \"").append(LocalDate.now()).append("\" =\n\n");

        ili.append("  IMPORTS\n");
        List<String> sortedImports = new ArrayList<>(importModels);
        java.util.Collections.sort(sortedImports);
        for (int i = 0; i < sortedImports.size(); i++) {
            ili.append("    ").append(sortedImports.get(i));
            if (i < sortedImports.size() - 1) {
                ili.append(",\n");
            } else {
                ili.append(";\n");
            }
        }
        ili.append("\n");

        Map<String, List<RuleViewInfo>> topicRules = new LinkedHashMap<>();
        for (RuleDefinition rule : rules) {
            for (TargetClass target : rule.targets()) {
                ParsedName parsed = parseScopedName(target.scopedName());
                String topicKey = parsed.model() + "." + parsed.topic();
                String targetViewName = NameMangler.toViewName(
                    rule.id().value() + "." + parsed.className());

                topicRules
                    .computeIfAbsent(topicKey, k -> new ArrayList<>())
                    .add(new RuleViewInfo(targetViewName, rule, parsed, target.scopedName()));
            }
        }

        boolean firstTopic = true;
        for (Map.Entry<String, List<RuleViewInfo>> entry : topicRules.entrySet()) {
            String topicKey = entry.getKey();
            List<RuleViewInfo> topicRuleViews = entry.getValue();

            String[] parts = topicKey.split("\\.", 2);
            String modelNamePart = parts[0];
            String topicName = parts.length > 1 ? parts[1] : parts[0];

            if (!firstTopic) {
                ili.append("\n");
            }
            firstTopic = false;

            ili.append("  VIEW TOPIC ").append(topicName).append("Checks =\n");
            ili.append("    DEPENDS ON ").append(modelNamePart).append(".").append(topicName).append(";\n\n");

            for (RuleViewInfo rvi : topicRuleViews) {
                ili.append("    VIEW ").append(rvi.viewName()).append("\n");
                ili.append("      PROJECTION OF ").append(rvi.scopedClassName()).append(";\n");
                ili.append("    =\n");
                ili.append("      ALL OF ").append(rvi.parsed().className()).append(";\n\n");

                ili.append("      !!@ name = ").append(rvi.rule().id().value()).append("\n");
                ili.append("      !!@ ilivalid.msg = \"").append(escapeIliString(rvi.rule().message())).append("\"\n");

                String constraintType = rvi.rule().severity() == RuleSeverity.WARNING
                    ? "CONSTRAINT"
                    : "MANDATORY CONSTRAINT";
                ili.append("      ").append(constraintType).append("\n");
                ili.append("        ").append(RUNTIME_MODEL_NAME)
                    .append(".check(\"").append(rvi.rule().id().value()).append("\");\n\n");

                ili.append("    END ").append(rvi.viewName()).append(";\n\n");
            }

            ili.append("  END ").append(topicName).append("Checks;\n");
        }

        ili.append("\nEND ").append(modelName).append(".\n");

        return new GeneratedModelResult(
            modelName,
            ili.toString(),
            contentHash,
            List.copyOf(importModels),
            warnings
        );
    }

    ParsedName parseScopedName(String scopedName) {
        int firstDot = scopedName.indexOf('.');
        if (firstDot < 0) {
            return new ParsedName(scopedName, "", "");
        }

        int secondDot = scopedName.indexOf('.', firstDot + 1);
        if (secondDot < 0) {
            return new ParsedName(
                scopedName.substring(0, firstDot),
                scopedName.substring(firstDot + 1),
                ""
            );
        }

        return new ParsedName(
            scopedName.substring(0, firstDot),
            scopedName.substring(firstDot + 1, secondDot),
            scopedName.substring(secondDot + 1)
        );
    }

    static String escapeIliString(String s) {
        if (s == null) return "";
        return s
            .replace("\\", "\\\\")
            .replace("\"", "\\\"");
    }

    record ParsedName(String model, String topic, String className) {}

    record RuleViewInfo(
        String viewName,
        RuleDefinition rule,
        ParsedName parsed,
        String scopedClassName
    ) {}
}

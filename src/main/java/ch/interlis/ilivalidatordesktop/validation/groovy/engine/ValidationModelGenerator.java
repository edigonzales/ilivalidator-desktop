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

/**
 * Generates a temporary INTERLIS model from a compiled {@link RuleSet}.
 *
 * <p>The generated model contains VIEW TOPICs with PROJECTION views that apply
 * constraints calling the generic {@code GroovyValidationRuntime.check(ruleId)}
 * function. This is the core mechanism that bridges user-defined Groovy rules
 * and the standard ilivalidator constraint evaluation pipeline.
 *
 * <h3>Generated model structure</h3>
 * <pre>{@code
 * INTERLIS 2.4;
 *
 * CONTRACTED MODEL GeneratedGroovyValidation_A37F8291
 *   AT "https://example.org/ilivalidator-desktop"
 *   VERSION "2026-06-09" =
 *
 *   IMPORTS CatalogModel, GroovyValidationRuntime;
 *
 *   VIEW TOPIC Checks =
 *     DEPENDS ON CatalogModel.Catalog;
 *
 *     VIEW Rule_title_present_Dataset
 *       PROJECTION OF CatalogModel.Catalog.Dataset;
 *     =
 *       ALL OF Dataset;
 *
 *       !!@ name = title-present
 *       !!@ ilivalid.msg = "Der Titel fehlt."
 *       MANDATORY CONSTRAINT
 *         GroovyValidationRuntime.check("title-present");
 *
 *     END Rule_title_present_Dataset;
 *
 *   END Checks;
 *
 * END GeneratedGroovyValidation_A37F8291.
 * }</pre>
 *
 * <h3>Model name</h3>
 * Uses the first 8 characters of the rule set's SHA-256 hash as suffix
 * ({@code GeneratedGroovyValidation_XXXXXXXX}), ensuring deterministic
 * and reproducible names.
 *
 * <h3>Constraint types</h3>
 * Rules with {@link RuleSeverity#ERROR} generate {@code MANDATORY CONSTRAINT}.
 * Rules with {@link RuleSeverity#WARNING} generate {@code CONSTRAINT}.
 */
public final class ValidationModelGenerator {

    /** Name of the stable runtime model declaring the check function. */
    public static final String RUNTIME_MODEL_NAME = "GroovyValidationRuntime";

    static final String MODEL_PREFIX = "GeneratedGroovyValidation_";
    static final String MODEL_AT = "https://example.org/ilivalidator-desktop";

    /**
     * Generates the additional INTERLIS model from a rule set.
     *
     * @param ruleSet the compiled rule set
     * @return the generated model result
     * @throws IllegalArgumentException if ruleSet is null or empty
     */
    public GeneratedModelResult generate(RuleSet ruleSet) {
        return generate(ruleSet, null);
    }

    /**
     * Generates the additional INTERLIS model with optional model validation.
     *
     * <p>If a {@link ch.interlis.ili2c.metamodel.TransferDescription} is provided,
     * target classes are validated against it. Warnings are emitted for classes
     * not found in the transfer description.
     *
     * @param ruleSet              the compiled rule set
     * @param transferDescription  the compiled model's transfer description, or null to skip validation
     * @return the generated model result
     */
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

    /**
     * Parses a scoped INTERLIS class name into model, topic, and class components.
     *
     * <p>Examples:
     * <ul>
     *   <li>{@code "Catalog.Topic.Dataset"} → model=Catalog, topic=Topic, className=Dataset</li>
     *   <li>{@code "MyModel.Topic"} → model=MyModel, topic=Topic, className=""</li>
     *   <li>{@code "MyModel"} → model=MyModel, topic="", className=""</li>
     * </ul>
     */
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

    /**
     * Escapes backslashes and double quotes for use in INTERLIS string literals.
     */
    static String escapeIliString(String s) {
        if (s == null) return "";
        return s
            .replace("\\", "\\\\")
            .replace("\"", "\\\"");
    }

    /**
     * The three components of a scoped INTERLIS class name.
     */
    record ParsedName(String model, String topic, String className) {}

    /**
     * All information needed to generate a single constraint view.
     */
    record RuleViewInfo(
        String viewName,
        RuleDefinition rule,
        ParsedName parsed,
        String scopedClassName
    ) {}
}

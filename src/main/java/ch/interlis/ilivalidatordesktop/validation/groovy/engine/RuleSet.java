package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleDefinition;

import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.List;

/**
 * An immutable collection of validated {@link RuleDefinition}s loaded from
 * one or more Groovy rule files.
 *
 * <p>A {@code RuleSet} is the output of the {@link GroovyRuleCompiler} and the
 * input to the {@link ValidationModelGenerator}. It ensures that:
 * <ul>
 *   <li>No duplicate rule IDs exist within the set</li>
 *   <li>The rule list is unmodifiable</li>
 *   <li>A deterministic {@link #contentHash()} is available for caching and
 *       reproducible model generation</li>
 * </ul>
 *
 * <p>The content hash is computed from the normalised content of all rules:
 * IDs, messages, severities, and target class names.
 */
public record RuleSet(
    List<RuleDefinition> rules,
    List<Path> sourceFiles
) {

    /**
     * Creates a validated, immutable rule set.
     *
     * @param rules       the rule definitions
     * @param sourceFiles the source files containing the rules
     * @throws IllegalArgumentException if duplicate rule IDs are found
     */
    public RuleSet {
        rules = Collections.unmodifiableList(List.copyOf(rules));
        sourceFiles = Collections.unmodifiableList(List.copyOf(sourceFiles));
        validateNoDuplicateIds(rules);
    }

    private static void validateNoDuplicateIds(List<RuleDefinition> rules) {
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (RuleDefinition rule : rules) {
            String id = rule.id().value();
            if (!seen.add(id)) {
                throw new IllegalArgumentException(
                    "Duplicate rule id: '" + id + "' in " + rule.source());
            }
        }
    }

    /**
     * Returns the SHA-256 hash of the normalised rule content.
     *
     * <p>Used as the model name suffix for reproducible generated INTERLIS models
     * (e.g. {@code GeneratedGroovyValidation_A37F8291}).
     *
     * @return a hex-encoded SHA-256 hash
     */
    public String contentHash() {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            for (RuleDefinition rule : rules) {
                md.update(rule.id().value().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                md.update(rule.message().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                md.update(rule.severity().name().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                for (var target : rule.targets()) {
                    md.update(target.scopedName().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                }
            }
            return bytesToHex(md.digest());
        } catch (Exception e) {
            throw new RuntimeException("Failed to compute content hash", e);
        }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    /**
     * Returns the number of rules in this set.
     */
    public int size() {
        return rules.size();
    }

    /**
     * Returns {@code true} if this set contains no rules.
     */
    public boolean isEmpty() {
        return rules.isEmpty();
    }
}

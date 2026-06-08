package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleDefinition;

import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.List;

public record RuleSet(
    List<RuleDefinition> rules,
    List<Path> sourceFiles
) {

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

    public int size() {
        return rules.size();
    }

    public boolean isEmpty() {
        return rules.isEmpty();
    }
}

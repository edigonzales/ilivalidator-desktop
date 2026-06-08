package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleId;

import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

public final class NameMangler {

    private static final Pattern SAFE_CHARS = Pattern.compile("[^a-zA-Z0-9_]");

    private NameMangler() {
    }

    public static String toViewName(String ruleId) {
        if (ruleId == null || ruleId.isEmpty()) {
            throw new IllegalArgumentException("ruleId must not be null or empty");
        }

        String safe = SAFE_CHARS.matcher(ruleId).replaceAll("_");

        if (!Character.isLetter(safe.charAt(0))) {
            safe = "Rule_" + safe;
        } else {
            safe = "Rule_" + safe;
        }

        return safe;
    }

    public static List<String> toUniqueViewNames(List<RuleId> ruleIds) {
        List<String> mangled = new ArrayList<>(ruleIds.size());
        Set<String> seen = new HashSet<>();

        for (RuleId ruleId : ruleIds) {
            String base = toViewName(ruleId.value());

            if (seen.add(base)) {
                mangled.add(base);
            } else {
                String unique = base + "_" + shortHash(ruleId.value());
                int suffix = 1;
                while (!seen.add(unique)) {
                    unique = base + "_" + shortHash(ruleId.value() + suffix);
                    suffix++;
                }
                mangled.add(unique);
            }
        }

        return mangled;
    }

    static String shortHash(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 4; i++) {
                sb.append(String.format("%02x", digest[i]));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("Failed to compute hash", e);
        }
    }
}

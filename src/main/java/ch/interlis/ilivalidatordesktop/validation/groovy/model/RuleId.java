package ch.interlis.ilivalidatordesktop.validation.groovy.model;

import java.util.regex.Pattern;

public record RuleId(String value) {

    private static final Pattern VALID_ID = Pattern.compile("[a-zA-Z][a-zA-Z0-9_.\\-]*");

    public RuleId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Rule id must not be null or blank");
        }
        if (!VALID_ID.matcher(value).matches()) {
            throw new IllegalArgumentException(
                "Invalid rule id: '" + value + "'. Must match " + VALID_ID.pattern());
        }
    }

    @Override
    public String toString() {
        return value;
    }
}

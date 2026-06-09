package ch.interlis.ilivalidatordesktop.validation.groovy.model;

import java.util.regex.Pattern;

/**
 * A stable, human-readable identifier for a validation rule.
 *
 * <p>Rule IDs must be unique within a loaded rule set and conform to the pattern
 * {@code [a-zA-Z][a-zA-Z0-9_.-]*}.
 *
 * <p>Examples: {@code title-present}, {@code identifier-unique},
 * {@code catalog.dataset.name-required}
 */
public record RuleId(String value) {

    private static final Pattern VALID_ID = Pattern.compile("[a-zA-Z][a-zA-Z0-9_.\\-]*");

    /**
     * Creates a rule ID.
     *
     * @param value the rule identifier string
     * @throws IllegalArgumentException if {@code value} is null, blank,
     *     or does not match the required pattern
     */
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

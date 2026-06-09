package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import java.util.Collections;
import java.util.Map;

/**
 * The result of evaluating a single rule against an object.
 *
 * <p>Used by the rule tester and test harness. The production path
 * (via {@code GroovyCheckIoxPlugin}) uses ilivalidator's {@code Value}
 * instead and does not currently use this type.
 *
 * <p>Possible outcomes:
 * <ul>
 *   <li>{@link Passed} – the check returned {@code true} (rule satisfied)</li>
 *   <li>{@link Failed} – the check returned {@code false} (violation),
 *       with optional message arguments for placeholder interpolation</li>
 *   <li>{@link Skipped} – the {@code where} filter returned {@code false}
 *       (rule not applicable to this object)</li>
 * </ul>
 */
public sealed interface RuleEvaluationResult {

    /** The rule passed (check returned {@code true}). */
    record Passed() implements RuleEvaluationResult {}

    /**
     * The rule failed (check returned {@code false}).
     *
     * @param messageArguments optional key-value pairs for message placeholder interpolation
     */
    record Failed(Map<String, Object> messageArguments) implements RuleEvaluationResult {
        public Failed {
            messageArguments = Collections.unmodifiableMap(Map.copyOf(messageArguments));
        }

        /** Creates a failed result with no message arguments. */
        public static Failed of() {
            return new Failed(Collections.emptyMap());
        }
    }

    /**
     * The rule was skipped (where filter returned {@code false}).
     *
     * @param reason a human-readable reason for skipping
     */
    record Skipped(String reason) implements RuleEvaluationResult {}
}

package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import java.util.Collections;
import java.util.Map;

public sealed interface RuleEvaluationResult {

    record Passed() implements RuleEvaluationResult {}

    record Failed(Map<String, Object> messageArguments) implements RuleEvaluationResult {
        public Failed {
            messageArguments = Collections.unmodifiableMap(Map.copyOf(messageArguments));
        }

        public static Failed of() {
            return new Failed(Collections.emptyMap());
        }
    }

    record Skipped(String reason) implements RuleEvaluationResult {}
}

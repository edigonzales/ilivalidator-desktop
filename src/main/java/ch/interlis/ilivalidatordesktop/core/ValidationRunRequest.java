package ch.interlis.ilivalidatordesktop.core;

import java.util.Collections;
import java.util.List;

/**
 * Request for a validation run.
 *
 * @param dataFiles          List of absolute file paths (or URLs / ilidata:... strings)
 * @param options            Validation options to apply
 * @param ruleSetReferences  Groovy rule files (enabled/disabled)
 */
public record ValidationRunRequest(
    List<String> dataFiles,
    ValidationOptions options,
    List<RuleSetReference> ruleSetReferences
) {
    public ValidationRunRequest {
        if (dataFiles == null) dataFiles = List.of();
        if (ruleSetReferences == null) ruleSetReferences = List.of();
        ruleSetReferences = Collections.unmodifiableList(List.copyOf(ruleSetReferences));
    }
}

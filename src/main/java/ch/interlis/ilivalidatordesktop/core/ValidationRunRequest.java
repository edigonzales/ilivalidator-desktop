package ch.interlis.ilivalidatordesktop.core;

import java.nio.file.Path;
import java.util.List;

/**
 * Request for a validation run.
 *
 * @param dataFiles List of absolute file paths (or URLs / ilidata:... strings)
 * @param options   Validation options to apply
 * @param ruleFile  Optional path to a Groovy rule file (nullable)
 */
public record ValidationRunRequest(
    List<String> dataFiles,
    ValidationOptions options,
    Path ruleFile
) {}

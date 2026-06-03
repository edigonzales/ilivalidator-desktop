package ch.interlis.ilivalidatordesktop.core;

import java.util.List;

/**
 * Request for a validation run.
 *
 * @param dataFiles List of absolute file paths (or URLs / ilidata:... strings)
 * @param options   Validation options to apply
 */
public record ValidationRunRequest(
    List<String> dataFiles,
    ValidationOptions options
) {}

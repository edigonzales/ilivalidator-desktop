package ch.interlis.ilivalidatordesktop.core;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Result of a validation run.
 *
 * @param ok          true if validation passed
 * @param startedAt   start timestamp
 * @param finishedAt  end timestamp
 * @param duration    elapsed duration
 * @param messages    structured validation messages
 * @param rawLog      complete raw log text
 * @param runMetadata metadata about the run (data files, models used, etc.)
 */
public record ValidationRunResult(
    boolean ok,
    Instant startedAt,
    Instant finishedAt,
    Duration duration,
    List<ValidationMessage> messages,
    String rawLog,
    Map<String, String> runMetadata
) {}

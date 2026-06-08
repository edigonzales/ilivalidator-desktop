package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleDefinition;

import java.time.Duration;

public record RuleTestResult(
    RuleDefinition rule,
    String objectTag,
    String objectTid,
    RuleEvaluationResult result,
    Duration duration,
    Throwable exception
) {

    public boolean isPassed() {
        return result instanceof RuleEvaluationResult.Passed;
    }

    public boolean isFailed() {
        return result instanceof RuleEvaluationResult.Failed;
    }

    public boolean isSkipped() {
        return result instanceof RuleEvaluationResult.Skipped;
    }

    public boolean hasError() {
        return exception != null;
    }

    public String description() {
        StringBuilder sb = new StringBuilder();
        sb.append("[").append(result instanceof RuleEvaluationResult.Passed ? "PASSED"
            : result instanceof RuleEvaluationResult.Failed ? "FAILED"
            : result instanceof RuleEvaluationResult.Skipped ? "SKIPPED" : "ERROR").append("]");
        sb.append(" rule=").append(rule.id().value());
        sb.append(" source=").append(rule.source());
        sb.append(" target=").append(rule.targets());
        if (objectTid != null) {
            sb.append(" tid=").append(objectTid);
        }
        sb.append(" dur=").append(duration.toMillis()).append("ms");
        if (result instanceof RuleEvaluationResult.Failed failed
            && !failed.messageArguments().isEmpty()) {
            sb.append(" args=").append(failed.messageArguments());
        }
        if (result instanceof RuleEvaluationResult.Skipped skipped) {
            sb.append(" reason=").append(skipped.reason());
        }
        if (exception != null) {
            String msg = exception.getMessage();
            sb.append(" error=").append(msg != null ? msg : exception.getClass().getSimpleName());
        }
        return sb.toString();
    }

    @Override
    public String toString() {
        return description();
    }
}

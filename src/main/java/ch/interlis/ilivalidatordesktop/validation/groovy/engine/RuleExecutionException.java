package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleDefinition;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleId;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSource;

public class RuleExecutionException extends RuntimeException {

    private final RuleId ruleId;
    private final RuleSource ruleSource;
    private final String selfTid;

    public RuleExecutionException(RuleDefinition rule, String selfTid, String message, Throwable cause) {
        super(message, cause);
        this.ruleId = rule.id();
        this.ruleSource = rule.source();
        this.selfTid = selfTid;
    }

    public RuleExecutionException(RuleDefinition rule, String selfTid, String message) {
        super(message);
        this.ruleId = rule.id();
        this.ruleSource = rule.source();
        this.selfTid = selfTid;
    }

    public RuleId ruleId() {
        return ruleId;
    }

    public RuleSource ruleSource() {
        return ruleSource;
    }

    public String selfTid() {
        return selfTid;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("RuleExecutionException");
        sb.append(" rule=").append(ruleId.value());
        if (ruleSource != null) {
            sb.append(" source=").append(ruleSource);
        }
        if (selfTid != null) {
            sb.append(" object=").append(selfTid);
        }
        String msg = getMessage();
        if (msg != null) {
            sb.append(": ").append(msg);
        }
        return sb.toString();
    }
}

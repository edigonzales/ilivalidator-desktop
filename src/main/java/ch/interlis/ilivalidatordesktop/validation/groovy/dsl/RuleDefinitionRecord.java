package ch.interlis.ilivalidatordesktop.validation.groovy.dsl;

import ch.interlis.ilivalidatordesktop.validation.groovy.api.RulePredicate;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleDefinition;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleId;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSeverity;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSource;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.TargetClass;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

class RuleDefinitionRecord implements RuleDefinition {

    private final RuleId id;
    private final String message;
    private final RuleSeverity severity;
    private final List<TargetClass> targets;
    private final RulePredicate wherePredicate;
    private final RulePredicate checkPredicate;
    private final RuleSource source;

    RuleDefinitionRecord(
        RuleId id,
        String message,
        RuleSeverity severity,
        List<TargetClass> targets,
        RulePredicate wherePredicate,
        RulePredicate checkPredicate,
        RuleSource source
    ) {
        this.id = id;
        this.message = message;
        this.severity = severity;
        this.targets = targets;
        this.wherePredicate = wherePredicate;
        this.checkPredicate = checkPredicate;
        this.source = source;
    }

    @Override
    public RuleId id() { return id; }

    @Override
    public String message() { return message; }

    @Override
    public RuleSeverity severity() { return severity; }

    @Override
    public List<TargetClass> targets() { return targets; }

    @Override
    public Optional<RulePredicate> where() {
        return Optional.ofNullable(wherePredicate);
    }

    @Override
    public RulePredicate check() { return checkPredicate; }

    @Override
    public RuleSource source() { return source; }

    @Override
    public Map<String, Object> metadata() { return Collections.emptyMap(); }
}

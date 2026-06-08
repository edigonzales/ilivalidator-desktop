package ch.interlis.ilivalidatordesktop.validation.groovy.model;

import ch.interlis.ilivalidatordesktop.validation.groovy.api.RulePredicate;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface RuleDefinition {

    RuleId id();

    String message();

    RuleSeverity severity();

    List<TargetClass> targets();

    Optional<RulePredicate> where();

    RulePredicate check();

    RuleSource source();

    Map<String, Object> metadata();
}

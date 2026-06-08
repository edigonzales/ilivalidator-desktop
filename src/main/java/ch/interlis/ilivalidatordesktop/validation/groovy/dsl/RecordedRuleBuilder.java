package ch.interlis.ilivalidatordesktop.validation.groovy.dsl;

import ch.interlis.ilivalidatordesktop.validation.groovy.api.RulePredicate;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSeverity;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.TargetClass;

import groovy.lang.Closure;

import java.util.ArrayList;
import java.util.List;

class RecordedRuleBuilder {

    private final String id;
    private final RuleSeverity severity;
    private final List<TargetClass> targets = new ArrayList<>();
    private String message;
    private Closure<?> whereClosure;
    private Closure<?> checkClosure;

    RecordedRuleBuilder(String id, RuleSeverity severity) {
        this.id = id;
        this.severity = severity;
    }

    void target(String scopedName) {
        targets.add(TargetClass.of(scopedName));
    }

    void message(String msg) {
        this.message = msg;
    }

    void where(Closure<?> closure) {
        this.whereClosure = closure;
    }

    void check(Closure<?> closure) {
        this.checkClosure = closure;
    }

    RulePredicate wrapPredicate(Closure<?> closure) {
        if (closure == null) {
            return null;
        }
        return (self, ctx) -> {
            Object result;
            if (closure.getMaximumNumberOfParameters() <= 1) {
                result = closure.call(self);
            } else {
                result = closure.call(self, ctx);
            }
            if (result == null) {
                return false;
            }
            if (result instanceof Boolean) {
                return (Boolean) result;
            }
            return true;
        };
    }

    RuleDefinitionRecord build(ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSource source) {
        if (id == null || id.isBlank()) {
            throw new IllegalStateException("Rule id is required");
        }
        if (targets.isEmpty()) {
            throw new IllegalStateException(
                "Rule '" + id + "': at least one target class is required via 'on'");
        }
        if (message == null || message.isBlank()) {
            throw new IllegalStateException("Rule '" + id + "': message is required");
        }
        if (checkClosure == null) {
            throw new IllegalStateException("Rule '" + id + "': check is required");
        }

        return new RuleDefinitionRecord(
            new ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleId(id),
            message,
            severity,
            List.copyOf(targets),
            wrapPredicate(whereClosure),
            wrapPredicate(checkClosure),
            source
        );
    }
}

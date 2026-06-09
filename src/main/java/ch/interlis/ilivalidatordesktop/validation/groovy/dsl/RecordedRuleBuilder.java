package ch.interlis.ilivalidatordesktop.validation.groovy.dsl;

import ch.interlis.ilivalidatordesktop.validation.groovy.api.RulePredicate;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSeverity;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.TargetClass;

import groovy.lang.Closure;

import java.util.ArrayList;
import java.util.List;

/**
 * Accumulates the DSL method calls for a single rule and produces a
 * validated {@link RuleDefinitionRecord}.
 *
 * <p>This is an internal class that bridges the {@link DslContext} (which
 * receives the user's DSL calls like {@code on}, {@code message}, {@code check})
 * and the final {@link RuleDefinitionRecord}.
 *
 * <p>Validation is performed in {@link #build(ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSource)}:
 * <ul>
 *   <li>Rule ID must not be blank</li>
 *   <li>At least one target class via {@code on}</li>
 *   <li>A non-blank {@code message}</li>
 *   <li>A {@code check} closure</li>
 * </ul>
 *
 * <p>Groovy closures are wrapped into {@link RulePredicate} via
 * {@link #wrapPredicate(Closure)}, which automatically adapts to the arity
 * (one parameter = {@code self} only; two parameters = {@code self, ctx}).
 * A closure that returns {@code null} is treated as {@code false} (violation).
 */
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

    /**
     * Called by {@link DslContext#on(String)}.
     */
    void target(String scopedName) {
        targets.add(TargetClass.of(scopedName));
    }

    /**
     * Set the user-facing error/warning message.
     */
    void message(String msg) {
        this.message = msg;
    }

    /**
     * Set the optional where filter closure.
     */
    void where(Closure<?> closure) {
        this.whereClosure = closure;
    }

    /**
     * Set the required check closure.
     */
    void check(Closure<?> closure) {
        this.checkClosure = closure;
    }

    /**
     * Wraps a Groovy closure into a {@link RulePredicate}.
     *
     * <p>Adapts to closure arity:
     * <ul>
     *   <li>0 or 1 parameter: called with {@code self} only</li>
     *   <li>2 or more: called with {@code self, ctx}</li>
     * </ul>
     *
     * <p>Returns {@code false} if the closure result is {@code null}.
     * Non-Boolean results are treated as {@code true} (pass) for safety,
     * as Groovy truthiness can vary.
     *
     * @param closure the Groovy closure, or {@code null}
     * @return the wrapped predicate, or {@code null} if closure is null
     */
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

    /**
     * Builds and validates the final rule definition.
     *
     * @param source the source location for the entire rule set
     * @return the validated definition
     * @throws IllegalStateException if required fields are missing
     */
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

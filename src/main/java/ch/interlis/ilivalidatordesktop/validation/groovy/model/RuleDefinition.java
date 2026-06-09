package ch.interlis.ilivalidatordesktop.validation.groovy.model;

import ch.interlis.ilivalidatordesktop.validation.groovy.api.RulePredicate;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A fully resolved validation rule with its ID, targets, message, severity,
 * check predicate, and optional where filter.
 *
 * <p>Created by the DSL during rule compilation and used by the validation
 * engine at runtime. Each {@code RuleDefinition} corresponds to one
 * {@code mandatory('id') { ... }} or {@code warning('id') { ... }} block
 * in a Groovy rule file.
 */
public interface RuleDefinition {

    /**
     * The unique identifier of this rule within the rule set.
     */
    RuleId id();

    /**
     * The user-facing error/warning message.
     *
     * <p>May contain placeholders like {@code {identifier}} that are
     * interpolated with attribute values from the current object.
     */
    String message();

    /**
     * The severity: {@link RuleSeverity#ERROR} or {@link RuleSeverity#WARNING}.
     */
    RuleSeverity severity();

    /**
     * The INTERLIS classes this rule applies to.
     *
     * <p>A rule with multiple targets generates separate constraints for each class.
     */
    List<TargetClass> targets();

    /**
     * Optional filter predicate applied before the check.
     *
     * <p>Semantics:
     * <ul>
     *   <li>If absent, the check runs for every object of the target class.</li>
     *   <li>If present and returns {@code false}, the rule is skipped for this object.</li>
     *   <li>If present and returns {@code true}, the check is executed.</li>
     * </ul>
     */
    Optional<RulePredicate> where();

    /**
     * The main validation predicate. Must not be null.
     *
     * <p>Called after the optional {@link #where()} filter.
     * Returns {@code true} if the object satisfies the rule, {@code false} if it violates it.
     */
    RulePredicate check();

    /**
     * The source location (file, line, column) where this rule was defined.
     */
    RuleSource source();

    /**
     * Additional metadata associated with this rule.
     *
     * <p>Currently unused; reserved for future extensions like tags, categories,
     * or custom rule attributes.
     */
    Map<String, Object> metadata();
}

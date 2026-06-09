package ch.interlis.ilivalidatordesktop.validation.groovy.api;

/**
 * A predicate that evaluates a rule condition against the current object and context.
 *
 * <p>Used as the core logic in both {@code where} and {@code check} closures
 * of a Groovy validation rule.
 *
 * <p>Implementations should return:
 * <ul>
 *   <li>{@code true} – the condition passes (valid)</li>
 *   <li>{@code false} – the condition fails (violation)</li>
 * </ul>
 *
 * <p>Exceptions thrown during evaluation are caught by the engine and reported
 * as rule execution errors with source location and rule ID.
 *
 * <h3>Single- vs two-parameter closures</h3>
 * The Groovy DSL supports both forms:
 * <pre>{@code
 * // self only
 * check { self -> self.text('title') != null }
 *
 * // self and context
 * check { self, ctx -> ctx.exists('Model.Topic.Ref', 'id', self.text('refId')) }
 * }</pre>
 * The engine automatically adapts the closure arity.
 *
 * @see IliObject
 * @see ValidationContext
 */
@FunctionalInterface
public interface RulePredicate {

    /**
     * Evaluates the predicate.
     *
     * @param self    the current INTERLIS object being validated
     * @param context the validation context for cross-object queries
     * @return {@code true} if the condition holds
     * @throws Exception on unexpected errors; will be caught and reported by the engine
     */
    boolean evaluate(IliObject self, ValidationContext context) throws Exception;
}

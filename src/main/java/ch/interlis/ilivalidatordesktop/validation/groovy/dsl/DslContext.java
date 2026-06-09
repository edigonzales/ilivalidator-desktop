package ch.interlis.ilivalidatordesktop.validation.groovy.dsl;

import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSeverity;

/**
 * Delegates DSL method calls from a rule body closure to the {@link RecordedRuleBuilder}.
 *
 * <p>Inside a {@code mandatory('id') { ... }} or {@code warning('id') { ... }} block,
 * this object is set as the closure delegate. It provides the following methods:
 *
 * <ul>
 *   <li>{@link #on(String)} – a single target class (scoped INTERLIS name)</li>
 *   <li>{@link #on(java.util.List)} – multiple target classes via a list</li>
 *   <li>{@link #on(String...)} – multiple target classes via varargs</li>
 *   <li>{@link #message(String)} – the error/warning message</li>
 *   <li>{@link #where(groovy.lang.Closure)} – optional filter predicate</li>
 *   <li>{@link #check(groovy.lang.Closure)} – required validation predicate</li>
 * </ul>
 *
 * <p>Example usage in a Groovy rule file:
 * <pre>{@code
 * mandatory('title-present') {
 *     on 'Example.Topic.Dataset'
 *     message 'Der Titel fehlt.'
 *     check { self -> self.text('title') != null }
 * }
 * }</pre>
 */
class DslContext {

    private final RecordedRuleBuilder builder;
    private final RuleSeverity severity;

    DslContext(RecordedRuleBuilder builder, RuleSeverity severity) {
        this.builder = builder;
        this.severity = severity;
    }

    /**
     * Sets a single target INTERLIS class.
     *
     * @param scopedName the fully qualified class name, e.g. {@code "Catalog.Topic.Dataset"}
     */
    void on(String scopedName) {
        builder.target(scopedName);
    }

    /**
     * Sets multiple target INTERLIS classes.
     *
     * @param scopedNames the list of fully qualified class names
     */
    void on(java.util.List<String> scopedNames) {
        for (String name : scopedNames) {
            builder.target(name);
        }
    }

    /**
     * Sets multiple target INTERLIS classes via varargs.
     *
     * @param scopedNames the fully qualified class names
     */
    void on(String... scopedNames) {
        for (String name : scopedNames) {
            builder.target(name);
        }
    }

    /**
     * Sets the error/warning message for this rule.
     *
     * <p>The message may contain placeholders like {@code {identifier}}
     * that are interpolated with attribute values from the current object
     * at validation time.
     *
     * @param msg the user-facing message
     */
    void message(String msg) {
        builder.message(msg);
    }

    /**
     * Sets an optional where filter predicate.
     *
     * <p>The where closure receives {@code self} (and optionally {@code ctx})
     * and must return a boolean. If it returns {@code false}, the rule is
     * skipped for the current object (treated as passed).
     *
     * @param closure a Groovy closure returning boolean
     */
    void where(groovy.lang.Closure<?> closure) {
        builder.where(closure);
    }

    /**
     * Sets the required check predicate.
     *
     * <p>The check closure receives {@code self} (and optionally {@code ctx})
     * and must return a boolean. If it returns {@code false} or {@code null},
     * the validation produces an error/warning with the rule's message.
     *
     * @param closure a Groovy closure returning boolean
     */
    void check(groovy.lang.Closure<?> closure) {
        builder.check(closure);
    }
}

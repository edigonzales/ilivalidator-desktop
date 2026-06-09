package ch.interlis.ilivalidatordesktop.validation.groovy.dsl;

import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSeverity;

import groovy.lang.Closure;

import java.util.ArrayList;
import java.util.List;

/**
 * The top-level DSL entry point for defining validation rules.
 *
 * <p>Within a {@code rules { }} block, users call {@link #mandatory(String, Closure)}
 * and {@link #warning(String, Closure)} to define individual rules. This class
 * collects all rule definitions and returns them as an unmodifiable list.
 *
 * <p>This class is internal to the DSL engine. It is instantiated by the
 * {@link ValidationRuleScript} base class and set as the delegate of the
 * user's {@code rules { }} closure.
 *
 * <p>Corresponding Groovy syntax:
 * <pre>{@code
 * rules {
 *     mandatory('title-present') {
 *         on 'Example.Topic.Dataset'
 *         message 'Title is required.'
 *         check { self -> self.text('title') != null }
 *     }
 *
 *     warning('contact-recommended') {
 *         on 'Example.Topic.Dataset'
 *         message 'A contact point is recommended.'
 *         check { self -> self.text('contactPoint') != null }
 *     }
 * }
 * }</pre>
 */
class RulesDsl {

    private final List<RuleDefinitionRecord> rules = new ArrayList<>();
    private final ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSource source;

    RulesDsl(ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSource source) {
        this.source = source;
    }

    /**
     * Defines a mandatory rule ({@link RuleSeverity#ERROR}).
     *
     * @param id      the unique rule identifier (alphanumeric, dots, hyphens, underscores)
     * @param closure the rule body closure delegated to a {@link DslContext}
     */
    void mandatory(String id, Closure<?> closure) {
        RecordedRuleBuilder builder = new RecordedRuleBuilder(id, RuleSeverity.ERROR);
        DslContext ctx = new DslContext(builder, RuleSeverity.ERROR);
        closure.setDelegate(ctx);
        closure.setResolveStrategy(Closure.DELEGATE_ONLY);
        closure.call();
        rules.add(builder.build(source));
    }

    /**
     * Defines a warning rule ({@link RuleSeverity#WARNING}).
     *
     * <p>Warning rules do not cause validation failure but are reported
     * as warnings in the ilivalidator output.
     *
     * @param id      the unique rule identifier
     * @param closure the rule body closure delegated to a {@link DslContext}
     */
    void warning(String id, Closure<?> closure) {
        RecordedRuleBuilder builder = new RecordedRuleBuilder(id, RuleSeverity.WARNING);
        DslContext ctx = new DslContext(builder, RuleSeverity.WARNING);
        closure.setDelegate(ctx);
        closure.setResolveStrategy(Closure.DELEGATE_ONLY);
        closure.call();
        rules.add(builder.build(source));
    }

    /**
     * Returns the collected rules as an unmodifiable list.
     */
    List<RuleDefinitionRecord> getRules() {
        return List.copyOf(rules);
    }
}

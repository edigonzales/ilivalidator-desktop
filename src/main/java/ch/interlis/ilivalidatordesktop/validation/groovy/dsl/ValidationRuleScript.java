package ch.interlis.ilivalidatordesktop.validation.groovy.dsl;

import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleSet;

import groovy.lang.Closure;
import groovy.lang.DelegatesTo;
import groovy.lang.Script;

import java.util.List;

/**
 * Base class for all Groovy validation rule scripts.
 *
 * <p>Every {@code .groovy} rule file is compiled as a subclass of this script.
 * The Groovy compiler is configured with this class as the script base class
 * (see {@code CompilerConfiguration.setScriptBaseClass()}).
 *
 * <h3>Lifecycle</h3>
 * <ol>
 *   <li>The Groovy compiler parses the file and creates a subclass of this class.</li>
 *   <li>The script is instantiated and {@link Script#run()} is called.</li>
 *   <li>The {@link #rules(Closure)} method is invoked from the script body,
 *       collecting all rule definitions via the {@link RulesDsl}.</li>
 *   <li>After execution, {@link #buildRuleSet()} is called to validate and
 *       assemble the final {@link RuleSet}.</li>
 * </ol>
 *
 * <h3>Restrictions</h3>
 * Top-level code in the rule file runs during compilation, but
 * {@code check} and {@code where} closures are not executed at this stage.
 * Avoid side effects in top-level code. Helper methods and imports are
 * allowed.
 *
 * <p>Corresponding Groovy script structure:
 * <pre>{@code
 * // optional top-level helper methods
 * boolean blank(String s) { s == null || s.trim().isEmpty() }
 *
 * rules {
 *     mandatory('id') {
 *         on 'Model.Topic.Class'
 *         message 'Error message'
 *         check { self -> self.text('attr') != null }
 *     }
 * }
 * }</pre>
 */
public abstract class ValidationRuleScript extends Script {

    private final RulesDsl rulesDsl;

    protected ValidationRuleScript() {
        ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSource source =
            RuleSourceRecord.fromFile(getSourceFile());
        this.rulesDsl = new RulesDsl(source);
    }

    /**
     * Entry point for the DSL. Called from the Groovy script body.
     *
     * <p>The closure is executed with {@link RulesDsl} as its delegate,
     * enabling methods like {@code mandatory()} and {@code warning()} to be
     * called without a receiver.
     *
     * @param closure the {@code rules { }} block from the script
     */
    public void rules(
        @DelegatesTo(value = RulesDsl.class, strategy = Closure.DELEGATE_ONLY)
        Closure<?> closure) {

        closure.setDelegate(rulesDsl);
        closure.setResolveStrategy(Closure.DELEGATE_ONLY);
        closure.call();
    }

    /**
     * Builds the validated {@link RuleSet} from all collected rule definitions.
     *
     * <p>Validates that no duplicate rule IDs exist within the set.
     *
     * @return the compiled and validated rule set
     * @throws IllegalArgumentException if duplicate rule IDs are found
     */
    public RuleSet buildRuleSet() {
        List<ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleDefinition> defs =
            new java.util.ArrayList<>(rulesDsl.getRules());
        return new RuleSet(defs, List.of(getSourceFile()));
    }

    private java.nio.file.Path getSourceFile() {
        try {
            String name = this.getClass().getProtectionDomain()
                .getCodeSource().getLocation().getPath();
            return java.nio.file.Path.of(name);
        } catch (Exception e) {
            return java.nio.file.Path.of("unknown.groovy");
        }
    }
}

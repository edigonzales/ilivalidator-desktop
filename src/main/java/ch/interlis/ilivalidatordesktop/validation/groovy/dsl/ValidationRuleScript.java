package ch.interlis.ilivalidatordesktop.validation.groovy.dsl;

import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleSet;

import groovy.lang.Closure;
import groovy.lang.DelegatesTo;
import groovy.lang.Script;

import java.util.List;

public abstract class ValidationRuleScript extends Script {

    private final RulesDsl rulesDsl;

    protected ValidationRuleScript() {
        ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSource source =
            RuleSourceRecord.fromFile(getSourceFile());
        this.rulesDsl = new RulesDsl(source);
    }

    public void rules(
        @DelegatesTo(value = RulesDsl.class, strategy = Closure.DELEGATE_ONLY)
        Closure<?> closure) {

        closure.setDelegate(rulesDsl);
        closure.setResolveStrategy(Closure.DELEGATE_ONLY);
        closure.call();
    }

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

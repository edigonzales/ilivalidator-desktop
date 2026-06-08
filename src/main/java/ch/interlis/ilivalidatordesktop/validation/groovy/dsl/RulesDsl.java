package ch.interlis.ilivalidatordesktop.validation.groovy.dsl;

import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSeverity;

import groovy.lang.Closure;

import java.util.ArrayList;
import java.util.List;

class RulesDsl {

    private final List<RuleDefinitionRecord> rules = new ArrayList<>();
    private final ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSource source;

    RulesDsl(ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSource source) {
        this.source = source;
    }

    void mandatory(String id, Closure<?> closure) {
        RecordedRuleBuilder builder = new RecordedRuleBuilder(id, RuleSeverity.ERROR);
        DslContext ctx = new DslContext(builder, RuleSeverity.ERROR);
        closure.setDelegate(ctx);
        closure.setResolveStrategy(Closure.DELEGATE_ONLY);
        closure.call();
        rules.add(builder.build(source));
    }

    void warning(String id, Closure<?> closure) {
        RecordedRuleBuilder builder = new RecordedRuleBuilder(id, RuleSeverity.WARNING);
        DslContext ctx = new DslContext(builder, RuleSeverity.WARNING);
        closure.setDelegate(ctx);
        closure.setResolveStrategy(Closure.DELEGATE_ONLY);
        closure.call();
        rules.add(builder.build(source));
    }

    List<RuleDefinitionRecord> getRules() {
        return List.copyOf(rules);
    }
}

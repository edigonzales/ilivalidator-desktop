package ch.interlis.ilivalidatordesktop.validation.groovy.dsl;

import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSeverity;

class DslContext {

    private final RecordedRuleBuilder builder;
    private final RuleSeverity severity;

    DslContext(RecordedRuleBuilder builder, RuleSeverity severity) {
        this.builder = builder;
        this.severity = severity;
    }

    void on(String scopedName) {
        builder.target(scopedName);
    }

    void on(java.util.List<String> scopedNames) {
        for (String name : scopedNames) {
            builder.target(name);
        }
    }

    void on(String... scopedNames) {
        for (String name : scopedNames) {
            builder.target(name);
        }
    }

    void message(String msg) {
        builder.message(msg);
    }

    void where(groovy.lang.Closure<?> closure) {
        builder.where(closure);
    }

    void check(groovy.lang.Closure<?> closure) {
        builder.check(closure);
    }
}

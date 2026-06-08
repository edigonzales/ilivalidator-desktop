package ch.interlis.ilivalidatordesktop.validation.groovy.ilivalidator;

import ch.ehi.basics.settings.Settings;
import ch.interlis.ili2c.metamodel.TransferDescription;
import ch.interlis.ilivalidatordesktop.validation.groovy.api.RulePredicate;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.IomObjectIliWrapper;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleRegistry;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.InMemoryValidationContext;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleDefinition;
import ch.interlis.iom.IomObject;
import ch.interlis.iox.IoxValidationConfig;
import ch.interlis.iox_j.logging.LogEventFactory;
import ch.interlis.iox_j.validator.InterlisFunction;
import ch.interlis.iox_j.validator.ObjectPool;
import ch.interlis.iox_j.validator.Value;
import ch.interlis.ilivalidatordesktop.validation.groovy.api.IliObject;

public final class GroovyCheckIoxPlugin implements InterlisFunction {

    private RuleRegistry registry;
    private LogEventFactory logEventFactory;

    @Override
    public void init(
        TransferDescription td,
        Settings settings,
        IoxValidationConfig validationConfig,
        ObjectPool objectPool,
        LogEventFactory logEventFactory
    ) {
        this.registry = RuleRegistry.requireFrom(settings);
        this.logEventFactory = logEventFactory;
    }

    @Override
    public Value evaluate(
        String validationKind,
        String usageScope,
        IomObject mainObj,
        Value[] actualArguments
    ) {
        if (actualArguments == null || actualArguments.length < 1) {
            logEventFactory.logErrorMsg(
                "GroovyCheckIoxPlugin: expected 1 argument (ruleId), got 0");
            return Value.createUndefined();
        }

        String ruleId = actualArguments[0].getValue();
        if (ruleId == null) {
            logEventFactory.logErrorMsg(
                "GroovyCheckIoxPlugin: ruleId argument is null");
            return Value.createUndefined();
        }

        RuleDefinition rule = registry.get(ruleId);
        if (rule == null) {
            logEventFactory.logErrorMsg(
                "GroovyCheckIoxPlugin: unknown ruleId '" + ruleId + "'");
            return Value.createUndefined();
        }

        try {
            IliObject self = new IomObjectIliWrapper(mainObj);
            InMemoryValidationContext ctx = new InMemoryValidationContext();

            if (rule.where().isPresent()) {
                RulePredicate wherePred = rule.where().get();
                try {
                    boolean whereResult = wherePred.evaluate(self, ctx);
                    if (!whereResult) {
                        return Value.createSkipEvaluation();
                    }
                } catch (Exception e) {
                    logEventFactory.logErrorMsg(
                        "GroovyCheckIoxPlugin: error in 'where' clause for rule '"
                            + ruleId + "': " + e.getMessage());
                    return Value.createUndefined();
                }
            }

            RulePredicate checkPred = rule.check();
            try {
                boolean checkResult = checkPred.evaluate(self, ctx);
                return new Value(checkResult);
            } catch (Exception e) {
                logEventFactory.logErrorMsg(
                    "GroovyCheckIoxPlugin: error in 'check' clause for rule '"
                        + ruleId + "': " + e.getMessage());
                return Value.createUndefined();
            }

        } catch (Exception e) {
            logEventFactory.logErrorMsg(
                "GroovyCheckIoxPlugin: unexpected error evaluating rule '"
                    + ruleId + "': " + e.getMessage());
            return Value.createUndefined();
        }
    }

    @Override
    public String getQualifiedIliName() {
        return "GroovyValidationRuntime.check";
    }
}

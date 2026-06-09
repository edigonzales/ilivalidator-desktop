package ch.interlis.ilivalidatordesktop.validation.groovy.ilivalidator;

import ch.ehi.basics.settings.Settings;
import ch.interlis.ili2c.metamodel.TransferDescription;
import ch.interlis.ilivalidatordesktop.validation.groovy.api.RulePredicate;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.IomObjectIliWrapper;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleRegistry;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.PooledValidationContext;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleDefinition;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.TargetClass;
import ch.interlis.iom.IomObject;
import ch.interlis.iox.IoxValidationConfig;
import ch.interlis.iox_j.logging.LogEventFactory;
import ch.interlis.iox_j.validator.InterlisFunction;
import ch.interlis.iox_j.validator.ObjectPool;
import ch.interlis.iox_j.validator.Value;
import ch.interlis.ilivalidatordesktop.validation.groovy.api.IliObject;

import java.util.HashSet;
import java.util.Set;

/**
 * The single generic INTERLIS function that dispatches to all Groovy rules.
 *
 * <p>Registered with ilivalidator as {@code GroovyValidationRuntime.check},
 * this function is called from the generated INTERLIS constraint:
 *
 * <pre>{@code
 * MANDATORY CONSTRAINT
 *   GroovyValidationRuntime.check("title-present");
 * }</pre>
 *
 * <h3>Execution flow</h3>
 * <ol>
 *   <li>Retrieve the {@link RuleRegistry} from ilivalidator {@link Settings}</li>
 *   <li>Look up the rule by its ID from the function argument</li>
 *   <li>Wrap the current {@link IomObject} as {@link IliObject}</li>
 *   <li>Build or retrieve the {@link PooledValidationContext} (lazy, shared per run)</li>
 *   <li>Execute {@code where} filter (if present) – skip evaluation on false</li>
 *   <li>Execute {@code check} predicate – return boolean result as {@link Value}</li>
 * </ol>
 *
 * <h3>Error handling</h3>
 * Errors are logged via {@link LogEventFactory} and produce {@link Value#createUndefined()},
 * which causes ilivalidator to report a validation error. This includes:
 * <ul>
 *   <li>Missing/wrong function arguments</li>
 *   <li>Unknown rule ID</li>
 *   <li>Exceptions in where/check closures</li>
 *   <li>Unexpected runtime errors</li>
 * </ul>
 *
 * <h3>Lifecycle</h3>
 * One instance per plugin registration. The function is called once per object
 * per constraint evaluation. The pooled context is built lazily on first use
 * and reused across all rule evaluations in the same validation run.
 */
public final class GroovyCheckIoxPlugin implements InterlisFunction {

    private static final String CONTEXT_KEY = "GroovyValidation.pooledContext";

    private RuleRegistry registry;
    private LogEventFactory logEventFactory;
    private ObjectPool objectPool;
    private PooledValidationContext pooledContext;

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
        this.objectPool = objectPool;
    }

    private PooledValidationContext getOrBuildContext() {
        if (pooledContext == null) {
            Set<String> targetClasses = new HashSet<>();
            for (RuleDefinition rule : registry.rules()) {
                for (TargetClass target : rule.targets()) {
                    targetClasses.add(target.scopedName());
                }
            }
            pooledContext = new PooledValidationContext(objectPool, targetClasses);
        }
        return pooledContext;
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
            PooledValidationContext ctx = getOrBuildContext();
            ctx.recordRuleInvocation(ruleId);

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

    /**
     * Returns the fully qualified INTERLIS function name.
     *
     * @return {@code "GroovyValidationRuntime.check"}
     */
    @Override
    public String getQualifiedIliName() {
        return "GroovyValidationRuntime.check";
    }
}

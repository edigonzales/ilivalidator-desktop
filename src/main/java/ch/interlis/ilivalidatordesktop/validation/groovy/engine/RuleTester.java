package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.iom.IomObject;
import ch.interlis.ilivalidatordesktop.validation.groovy.api.IliObject;
import ch.interlis.ilivalidatordesktop.validation.groovy.api.RulePredicate;
import ch.interlis.ilivalidatordesktop.validation.groovy.api.ValidationContext;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleDefinition;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.TargetClass;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class RuleTester {

    private final RuleSet ruleSet;

    public RuleTester(RuleSet ruleSet) {
        if (ruleSet == null) {
            throw new IllegalArgumentException("ruleSet must not be null");
        }
        this.ruleSet = ruleSet;
    }

    public List<RuleTestResult> test(IomObject iomObject, String targetClassName) {
        if (iomObject == null) {
            throw new IllegalArgumentException("iomObject must not be null");
        }
        IliObject self = new IomObjectIliWrapper(iomObject);
        InMemoryValidationContext ctx = new InMemoryValidationContext();
        return executeRules(self, targetClassName, ctx);
    }

    public List<RuleTestResult> test(
        IomObject iomObject,
        String targetClassName,
        ValidationContext context
    ) {
        if (iomObject == null) {
            throw new IllegalArgumentException("iomObject must not be null");
        }
        IliObject self = new IomObjectIliWrapper(iomObject);
        return executeRules(self, targetClassName, context);
    }

    public List<RuleTestResult> test(
        List<IomObject> iomObjects,
        String targetClassName
    ) {
        if (iomObjects == null) {
            throw new IllegalArgumentException("iomObjects must not be null");
        }
        InMemoryValidationContext ctx = new InMemoryValidationContext();
        List<IliObject> wrapped = new ArrayList<>(iomObjects.size());
        for (IomObject obj : iomObjects) {
            IliObject wrappedObj = new IomObjectIliWrapper(obj);
            wrapped.add(wrappedObj);
            ctx.addObject(targetClassName, wrappedObj);
        }

        List<RuleTestResult> allResults = new ArrayList<>();
        for (IomObject obj : iomObjects) {
            IliObject self = new IomObjectIliWrapper(obj);
            allResults.addAll(executeRules(self, targetClassName, ctx));
        }
        return allResults;
    }

    public RuleSet ruleSet() {
        return ruleSet;
    }

    private List<RuleTestResult> executeRules(
        IliObject self,
        String targetClassName,
        ValidationContext context
    ) {
        List<RuleTestResult> results = new ArrayList<>();

        for (RuleDefinition rule : ruleSet.rules()) {
            if (!ruleAppliesTo(rule, targetClassName)) {
                continue;
            }

            Instant start = Instant.now();
            RuleTestResult result;
            try {
                RuleEvaluationResult evalResult = evaluateRule(rule, self, context);
                result = new RuleTestResult(
                    rule,
                    self.objectTag(),
                    self.tid(),
                    evalResult,
                    Duration.between(start, Instant.now()),
                    null
                );
            } catch (RuleExecutionException e) {
                result = new RuleTestResult(
                    rule,
                    self.objectTag(),
                    self.tid(),
                    null,
                    Duration.between(start, Instant.now()),
                    e
                );
            } catch (Exception e) {
                RuleExecutionException wrapped = new RuleExecutionException(
                    rule, self.tid(),
                    "Unexpected error executing rule: " + e.getMessage(), e);
                result = new RuleTestResult(
                    rule,
                    self.objectTag(),
                    self.tid(),
                    null,
                    Duration.between(start, Instant.now()),
                    wrapped
                );
            }
            results.add(result);
        }

        return results;
    }

    static boolean ruleAppliesTo(RuleDefinition rule, String targetClassName) {
        if (targetClassName == null) {
            return false;
        }
        for (TargetClass target : rule.targets()) {
            if (targetClassName.endsWith(target.scopedName())) {
                return true;
            }
            if (targetClassName.equals(target.scopedName())) {
                return true;
            }
        }
        return false;
    }

    RuleEvaluationResult evaluateRule(
        RuleDefinition rule,
        IliObject self,
        ValidationContext context
    ) {
        if (rule.where().isPresent()) {
            RulePredicate wherePred = rule.where().get();
            boolean whereResult;
            try {
                whereResult = wherePred.evaluate(self, context);
            } catch (Exception e) {
                throw new RuleExecutionException(
                    rule, self.tid(),
                    "Error in 'where' clause: " + e.getMessage(), e);
            }
            if (!whereResult) {
                return new RuleEvaluationResult.Skipped("where clause evaluated to false");
            }
        }

        boolean checkResult;
        try {
            checkResult = rule.check().evaluate(self, context);
        } catch (Exception e) {
            throw new RuleExecutionException(
                rule, self.tid(),
                "Error in 'check' clause: " + e.getMessage(), e);
        }

        if (checkResult) {
            return new RuleEvaluationResult.Passed();
        }
        return RuleEvaluationResult.Failed.of();
    }
}

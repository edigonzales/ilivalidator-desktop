package ch.interlis.ilivalidatordesktop.validation.groovy.api;

@FunctionalInterface
public interface RulePredicate {

    boolean evaluate(IliObject self, ValidationContext context) throws Exception;
}

package ch.interlis.ilivalidatordesktop.validation.groovy.model;

/**
 * The severity of a validation rule.
 *
 * <p>Controls whether a rule violation is reported as an error or
 * a warning in ilivalidator output.
 *
 * <p>Currently supported severities:
 * <ul>
 *   <li>{@link #ERROR} – the rule must pass; violation is a validation error</li>
 *   <li>{@link #WARNING} – the rule should pass; violation is a validation warning</li>
 * </ul>
 */
public enum RuleSeverity {
    ERROR,
    WARNING
}

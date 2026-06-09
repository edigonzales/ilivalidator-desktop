package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.ehi.basics.settings.Settings;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleDefinition;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Runtime registry of all compiled rules for a single validation run.
 *
 * <p>Stores {@link RuleDefinition} objects keyed by their rule ID string.
 * The registry is passed through the ilivalidator {@link Settings} object
 * (using {@link #SETTINGS_KEY}) to make it available to the
 * {@link ch.interlis.ilivalidatordesktop.validation.groovy.ilivalidator.GroovyCheckIoxPlugin}
 * during constraint evaluation.
 *
 * <p>There is no static global registry. Each validation run creates its
 * own instance, eliminating thread-safety concerns when multiple validations
 * run in parallel.
 *
 * <h3>Integration pattern</h3>
 * <pre>{@code
 * RuleRegistry registry = new RuleRegistry(ruleSet);
 * RuleRegistry.storeIn(settings, registry);
 *
 * // Later, inside the iox plugin:
 * RuleRegistry registry = RuleRegistry.requireFrom(settings);
 * }</pre>
 */
public final class RuleRegistry {

    /**
     * The {@link Settings} transient object key under which the registry is stored.
     */
    public static final String SETTINGS_KEY = "GroovyValidation.ruleRegistry";

    private final Map<String, RuleDefinition> rulesById;
    private final RuleSet ruleSet;

    /**
     * Creates a registry from a compiled rule set.
     *
     * @param ruleSet the compiled rule set (must not be null)
     * @throws IllegalArgumentException if ruleSet is null
     */
    public RuleRegistry(RuleSet ruleSet) {
        if (ruleSet == null) {
            throw new IllegalArgumentException("ruleSet must not be null");
        }
        this.ruleSet = ruleSet;
        Map<String, RuleDefinition> map = new LinkedHashMap<>();
        for (RuleDefinition rule : ruleSet.rules()) {
            map.put(rule.id().value(), rule);
        }
        this.rulesById = Collections.unmodifiableMap(map);
    }

    /**
     * Looks up a rule by its ID.
     *
     * @param ruleId the rule identifier
     * @return the rule definition, or {@code null} if not found
     */
    public RuleDefinition get(String ruleId) {
        return rulesById.get(ruleId);
    }

    /**
     * Returns all registered rules as an unmodifiable list.
     */
    public List<RuleDefinition> rules() {
        return ruleSet.rules();
    }

    /**
     * Returns the underlying {@link RuleSet}.
     */
    public RuleSet ruleSet() {
        return ruleSet;
    }

    /**
     * Returns the number of rules in this registry.
     */
    public int size() {
        return rulesById.size();
    }

    /**
     * Stores a registry instance in the given Settings as a transient object.
     *
     * @param settings the ilivalidator settings object
     * @param registry the registry to store
     * @throws IllegalArgumentException if either argument is null
     */
    public static void storeIn(Settings settings, RuleRegistry registry) {
        if (settings == null || registry == null) {
            throw new IllegalArgumentException("settings and registry must not be null");
        }
        settings.setTransientObject(SETTINGS_KEY, registry);
    }

    /**
     * Retrieves the RuleRegistry from Settings, throwing if not found.
     *
     * @param settings the ilivalidator settings object
     * @return the stored registry
     * @throws IllegalStateException if no registry is found under {@link #SETTINGS_KEY}
     */
    public static RuleRegistry requireFrom(Settings settings) {
        if (settings == null) {
            throw new IllegalStateException("Settings must not be null");
        }
        Object obj = settings.getTransientObject(SETTINGS_KEY);
        if (obj instanceof RuleRegistry registry) {
            return registry;
        }
        throw new IllegalStateException(
            "RuleRegistry not found in Settings. Key: " + SETTINGS_KEY);
    }
}

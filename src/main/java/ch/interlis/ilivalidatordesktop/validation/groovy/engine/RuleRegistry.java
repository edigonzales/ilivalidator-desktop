package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.ehi.basics.settings.Settings;
import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleDefinition;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class RuleRegistry {

    public static final String SETTINGS_KEY = "GroovyValidation.ruleRegistry";

    private final Map<String, RuleDefinition> rulesById;
    private final RuleSet ruleSet;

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

    public RuleDefinition get(String ruleId) {
        return rulesById.get(ruleId);
    }

    public List<RuleDefinition> rules() {
        return ruleSet.rules();
    }

    public RuleSet ruleSet() {
        return ruleSet;
    }

    public int size() {
        return rulesById.size();
    }

    public static void storeIn(Settings settings, RuleRegistry registry) {
        if (settings == null || registry == null) {
            throw new IllegalArgumentException("settings and registry must not be null");
        }
        settings.setTransientObject(SETTINGS_KEY, registry);
    }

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

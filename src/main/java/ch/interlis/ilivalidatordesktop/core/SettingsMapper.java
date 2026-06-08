package ch.interlis.ilivalidatordesktop.core;

import ch.ehi.basics.settings.Settings;
import ch.interlis.iox_j.validator.ValidationConfig;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Central translator from GUI {@link ValidationOptions} to ilivalidator {@link Settings}.
 *
 * <p>Maps every CLI option to its corresponding string key.
 * Boolean options are only set when active, preserving ilivalidator defaults.</p>
 */
public final class SettingsMapper {

    private SettingsMapper() {
        // utility class
    }

    /**
     * Converts {@link ValidationOptions} into ilivalidator {@link Settings}.
     */
    public static Settings toSettings(ValidationOptions opts) {
        Settings s = new Settings();

        // --- Models ---
        setIfNotEmpty(s, "org.interlis2.validator.modelNames", joinSemicolon(opts.modelNames));
        setIfNotEmpty(s, "org.interlis2.validator.ilidirs", joinSemicolon(opts.modelDirectories));

        // --- Reference data ---
        setIfNotEmpty(s, "org.interlis2.validator.refData", joinSemicolon(opts.referenceData));
        setIfNotEmpty(s, "org.interlis2.validator.refMappingData", joinSemicolon(opts.referenceMappings));
        setIfNotBlank(s, "org.interlis2.validator.validationScope", opts.validationScope);
        if (opts.allObjectsAccessible) {
            s.setValue("org.interlis2.validator.allObjectsAccessible", "true");
        }

        // --- Configuration ---
        setIfNotBlank(s, "org.interlis2.validator.config", opts.configFile);
        setIfNotBlank(s, "org.interlis2.validator.metaConfig", opts.metaConfigFile);

        // --- Checks ---
        if (opts.forceTypeValidation) {
            s.setValue("org.interlis2.validator.forceTypeValidation", "true");
        }
        if (opts.disableAreaValidation) {
            s.setValue("org.interlis2.validator.disableAreaValidation", "true");
        }
        if (opts.disableConstraintValidation) {
            s.setValue("org.interlis2.validator.disableConstraintValidation", "true");
        }
        if (opts.multiplicityOff) {
            s.setValue("org.interlis2.validator.multiplicity", ValidationConfig.OFF);
        }
        if (opts.singlePass) {
            s.setValue("org.interlis2.validator.singlePass", "true");
        }

        // --- ITF / XTF / Geometry ---
        if (opts.allowItfAreaHoles) {
            s.setValue("org.interlis2.validator.allowItfAreaHoles", "true");
        }
        if (opts.simpleBoundary) {
            s.setValue("org.interlis2.validator.simpleBoundary", "true");
        }
        if (opts.skipPolygonBuilding) {
            s.setValue("ch.interlis.iox_j.validator.doItfLineTables", "do");
        }

        // --- Scope ---
        setIfNotEmpty(s, "org.interlis2.validator.mandatoryBaskets", joinSemicolon(opts.mandatoryBaskets));
        setIfNotEmpty(s, "org.interlis2.validator.optionalBaskets", joinSemicolon(opts.optionalBaskets));
        setIfNotEmpty(s, "org.interlis2.validator.bannedBaskets", joinSemicolon(opts.bannedBaskets));

        // --- Runtime parameters ---
        if (opts.runtimeParameters != null && !opts.runtimeParameters.isEmpty()) {
            s.setValue("org.interlis2.validator.runtimeParams",
                toRuntimeParameterString(opts.runtimeParameters));
        }

        // --- Logging ---
        setIfNotBlank(s, "org.interlis2.validator.logfile", opts.textLogFile);
        if (opts.logTime) {
            s.setValue("org.interlis2.validator.logtime", "true");
        }
        setIfNotBlank(s, "org.interlis2.validator.xtflog", opts.xtfLogFile);
        setIfNotBlank(s, "org.interlis2.validator.csvlog", opts.csvLogFile);
        if (opts.verbose) {
            s.setValue("org.interlis2.validator.verbose", "true");
        }
        if (opts.trace) {
            s.setValue("org.interlis2.validator.trace", "true");
        }

        // --- Plugins / Network ---
        setIfNotBlank(s, "org.interlis2.validator.pluginDir", opts.pluginFolder);
        setIfNotBlank(s, "org.interlis2.validator.proxy", opts.proxyHost);
        setIfNotBlank(s, "org.interlis2.validator.proxyPort", opts.proxyPort);

        return s;
    }

    // --- Helpers ---

    private static String joinSemicolon(List<String> list) {
        if (list == null || list.isEmpty()) return "";
        return list.stream()
            .filter(s -> s != null && !s.isBlank())
            .collect(Collectors.joining(";"));
    }

    private static String toRuntimeParameterString(Map<String, String> map) {
        if (map == null || map.isEmpty()) return "";
        return map.entrySet().stream()
            .map(e -> e.getKey() + "=" + e.getValue())
            .collect(Collectors.joining(";"));
    }

    private static void setIfNotBlank(Settings s, String key, String value) {
        if (value != null && !value.isBlank()) {
            s.setValue(key, value);
        }
    }

    private static void setIfNotEmpty(Settings s, String key, String value) {
        if (value != null && !value.isEmpty()) {
            s.setValue(key, value);
        }
    }
}

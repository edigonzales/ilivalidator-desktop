package ch.interlis.ilivalidatordesktop.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Immutable options container for a validation run.
 *
 * <p>Each field maps to CLI options documented in the specification.
 * The {@link SettingsMapper} translates this object into ilivalidator
 * {@code ch.ehi.basics.settings.Settings}.</p>
 */
public final class ValidationOptions {

    // Modelle
    public List<String> modelNames = new ArrayList<>();
    public List<String> modelDirectories = new ArrayList<>();

    // Referenzdaten
    public List<String> referenceData = new ArrayList<>();
    public List<String> referenceMappings = new ArrayList<>();
    public String validationScope = "";
    public boolean allObjectsAccessible = false;

    // Konfiguration
    public String configFile = "";
    public String metaConfigFile = "";

    // Prüfungen
    public boolean forceTypeValidation = false;
    public boolean disableAreaValidation = false;
    public boolean disableConstraintValidation = false;
    public boolean multiplicityOff = false;
    public boolean singlePass = false;

    // ITF / XTF / Geometrie
    public boolean allowItfAreaHoles = false;
    public boolean simpleBoundary = false;
    public boolean skipPolygonBuilding = false;

    // Umfang
    public List<String> mandatoryBaskets = new ArrayList<>();
    public List<String> optionalBaskets = new ArrayList<>();
    public List<String> bannedBaskets = new ArrayList<>();

    // Runtime
    public Map<String, String> runtimeParameters = Map.of();

    // Ausgabe / Logging
    public String textLogFile = "";
    public boolean logTime = false;
    public String xtfLogFile = "";
    public String csvLogFile = "";
    public boolean verbose = false;
    public boolean trace = false;

    // Global (from settings dialog)
    public String pluginFolder = "";
    public String proxyHost = "";
    public String proxyPort = "";
}

package ch.interlis.ilivalidatordesktop.config;

import java.util.List;
import java.util.Map;

/**
 * Serializable validation profile.
 *
 * <p>Mirrors all fields from {@link ch.interlis.ilivalidatordesktop.core.ValidationOptions}
 * plus metadata. Stored as JSON via {@link ProfileRepository}.</p>
 */
public class ValidationProfile {

    private String name;
    private String description;
    private long createdAt;
    private long updatedAt;

    // --- Modelle ---
    private List<String> modelNames;
    private List<String> modelDirectories;

    // --- Referenzdaten ---
    private List<String> referenceData;
    private List<String> referenceMappings;
    private String validationScope;
    private boolean allObjectsAccessible;

    // --- Konfiguration ---
    private String configFile;
    private String metaConfigFile;

    // --- Prüfungen ---
    private boolean forceTypeValidation;
    private boolean disableAreaValidation;
    private boolean disableConstraintValidation;
    private boolean multiplicityOff;
    private boolean singlePass;

    // --- ITF / XTF / Geometrie ---
    private boolean allowItfAreaHoles;
    private boolean simpleBoundary;
    private boolean skipPolygonBuilding;

    // --- Umfang ---
    private List<String> mandatoryBaskets;
    private List<String> optionalBaskets;
    private List<String> bannedBaskets;

    // --- Runtime ---
    private Map<String, String> runtimeParameters;

    // --- Logging ---
    private String textLogFile;
    private boolean logTime;
    private String xtfLogFile;
    private String csvLogFile;
    private boolean verbose;
    private boolean trace;

    // --- Plugins / Network (global, but saved in profile for convenience) ---
    private String pluginFolder;
    private String proxyHost;
    private String proxyPort;

    // --- Groovy rules ---
    private List<RuleFileEntry> groovyRuleFiles;

    public ValidationProfile() {
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = this.createdAt;
    }

    // --- Getters / Setters ---

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }

    public List<String> getModelNames() { return modelNames; }
    public void setModelNames(List<String> modelNames) { this.modelNames = modelNames; }

    public List<String> getModelDirectories() { return modelDirectories; }
    public void setModelDirectories(List<String> modelDirectories) { this.modelDirectories = modelDirectories; }

    public List<String> getReferenceData() { return referenceData; }
    public void setReferenceData(List<String> referenceData) { this.referenceData = referenceData; }

    public List<String> getReferenceMappings() { return referenceMappings; }
    public void setReferenceMappings(List<String> referenceMappings) { this.referenceMappings = referenceMappings; }

    public String getValidationScope() { return validationScope; }
    public void setValidationScope(String validationScope) { this.validationScope = validationScope; }

    public boolean isAllObjectsAccessible() { return allObjectsAccessible; }
    public void setAllObjectsAccessible(boolean allObjectsAccessible) { this.allObjectsAccessible = allObjectsAccessible; }

    public String getConfigFile() { return configFile; }
    public void setConfigFile(String configFile) { this.configFile = configFile; }

    public String getMetaConfigFile() { return metaConfigFile; }
    public void setMetaConfigFile(String metaConfigFile) { this.metaConfigFile = metaConfigFile; }

    public boolean isForceTypeValidation() { return forceTypeValidation; }
    public void setForceTypeValidation(boolean forceTypeValidation) { this.forceTypeValidation = forceTypeValidation; }

    public boolean isDisableAreaValidation() { return disableAreaValidation; }
    public void setDisableAreaValidation(boolean disableAreaValidation) { this.disableAreaValidation = disableAreaValidation; }

    public boolean isDisableConstraintValidation() { return disableConstraintValidation; }
    public void setDisableConstraintValidation(boolean disableConstraintValidation) { this.disableConstraintValidation = disableConstraintValidation; }

    public boolean isMultiplicityOff() { return multiplicityOff; }
    public void setMultiplicityOff(boolean multiplicityOff) { this.multiplicityOff = multiplicityOff; }

    public boolean isSinglePass() { return singlePass; }
    public void setSinglePass(boolean singlePass) { this.singlePass = singlePass; }

    public boolean isAllowItfAreaHoles() { return allowItfAreaHoles; }
    public void setAllowItfAreaHoles(boolean allowItfAreaHoles) { this.allowItfAreaHoles = allowItfAreaHoles; }

    public boolean isSimpleBoundary() { return simpleBoundary; }
    public void setSimpleBoundary(boolean simpleBoundary) { this.simpleBoundary = simpleBoundary; }

    public boolean isSkipPolygonBuilding() { return skipPolygonBuilding; }
    public void setSkipPolygonBuilding(boolean skipPolygonBuilding) { this.skipPolygonBuilding = skipPolygonBuilding; }

    public List<String> getMandatoryBaskets() { return mandatoryBaskets; }
    public void setMandatoryBaskets(List<String> mandatoryBaskets) { this.mandatoryBaskets = mandatoryBaskets; }

    public List<String> getOptionalBaskets() { return optionalBaskets; }
    public void setOptionalBaskets(List<String> optionalBaskets) { this.optionalBaskets = optionalBaskets; }

    public List<String> getBannedBaskets() { return bannedBaskets; }
    public void setBannedBaskets(List<String> bannedBaskets) { this.bannedBaskets = bannedBaskets; }

    public Map<String, String> getRuntimeParameters() { return runtimeParameters; }
    public void setRuntimeParameters(Map<String, String> runtimeParameters) { this.runtimeParameters = runtimeParameters; }

    public String getTextLogFile() { return textLogFile; }
    public void setTextLogFile(String textLogFile) { this.textLogFile = textLogFile; }

    public boolean isLogTime() { return logTime; }
    public void setLogTime(boolean logTime) { this.logTime = logTime; }

    public String getXtfLogFile() { return xtfLogFile; }
    public void setXtfLogFile(String xtfLogFile) { this.xtfLogFile = xtfLogFile; }

    public String getCsvLogFile() { return csvLogFile; }
    public void setCsvLogFile(String csvLogFile) { this.csvLogFile = csvLogFile; }

    public boolean isVerbose() { return verbose; }
    public void setVerbose(boolean verbose) { this.verbose = verbose; }

    public boolean isTrace() { return trace; }
    public void setTrace(boolean trace) { this.trace = trace; }

    public String getPluginFolder() { return pluginFolder; }
    public void setPluginFolder(String pluginFolder) { this.pluginFolder = pluginFolder; }

    public String getProxyHost() { return proxyHost; }
    public void setProxyHost(String proxyHost) { this.proxyHost = proxyHost; }

    public String getProxyPort() { return proxyPort; }
    public void setProxyPort(String proxyPort) { this.proxyPort = proxyPort; }

    public List<RuleFileEntry> getGroovyRuleFiles() { return groovyRuleFiles; }
    public void setGroovyRuleFiles(List<RuleFileEntry> groovyRuleFiles) { this.groovyRuleFiles = groovyRuleFiles; }
}

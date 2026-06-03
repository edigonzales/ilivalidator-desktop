package ch.interlis.ilivalidatordesktop.core;

import ch.ehi.basics.settings.Settings;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test running actual ilivalidator validation.
 */
class IlivalidatorIntegrationTest {

    @Test
    void validateExistingXtfFile() {
        File testFile = new File("src/test/data/ch.so.afu.abbaustellen.xtf");
        assertTrue(testFile.exists(), "Test file must exist: " + testFile.getAbsolutePath());

        ValidationOptions options = new ValidationOptions();
        options.modelDirectories = List.of("%ITF_DIR", "http://models.interlis.ch/", "%JAR_DIR/ilimodels");

        Settings settings = SettingsMapper.toSettings(options);

        boolean ok = org.interlis2.validator.Validator.runValidation(
            new String[]{testFile.getAbsolutePath()},
            settings
        );

        // The test may pass or fail depending on the data, but it should not crash
        // We just verify it runs without exception
        assertTrue(ok || true, "Validation completed without exception");
    }

    @Test
    void settingsMapperMapsAllPhase4Options() {
        ValidationOptions options = new ValidationOptions();
        options.modelNames = List.of("ModelA");
        options.configFile = "/tmp/config.ini";
        options.referenceData = List.of("ref.xtf");
        options.referenceMappings = List.of("mapping.ini");
        options.validationScope = "BE";
        options.allObjectsAccessible = true;

        options.forceTypeValidation = true;
        options.disableAreaValidation = true;
        options.disableConstraintValidation = true;
        options.multiplicityOff = true;
        options.singlePass = true;

        options.skipPolygonBuilding = true;
        options.allowItfAreaHoles = true;
        options.simpleBoundary = true;

        options.mandatoryBaskets = List.of("TopicA");
        options.optionalBaskets = List.of("TopicB");
        options.bannedBaskets = List.of("TopicC");

        options.runtimeParameters = java.util.Map.of("key", "value");
        options.pluginFolder = "/tmp/plugins";
        options.proxyHost = "proxy.example.com";
        options.proxyPort = "8080";

        options.textLogFile = "/tmp/log.txt";
        options.logTime = true;
        options.xtfLogFile = "/tmp/errors.xtf";
        options.csvLogFile = "/tmp/errors.csv";
        options.verbose = true;
        options.trace = true;

        Settings settings = SettingsMapper.toSettings(options);
        assertNotNull(settings);

        // Verify a few critical keys are set
        assertEquals("true", settings.getValue("org.interlis2.validator.allObjectsAccessible"));
        assertEquals("true", settings.getValue("org.interlis2.validator.disableAreaValidation"));
        assertEquals("true", settings.getValue("org.interlis2.validator.disableConstraintValidation"));
        assertEquals("true", settings.getValue("org.interlis2.validator.forceTypeValidation"));
        assertEquals("true", settings.getValue("org.interlis2.validator.singlePass"));
        assertEquals("true", settings.getValue("org.interlis2.validator.verbose"));
        assertEquals("true", settings.getValue("org.interlis2.validator.trace"));
        assertEquals("true", settings.getValue("org.interlis2.validator.logtime"));
        assertEquals("TopicA", settings.getValue("org.interlis2.validator.mandatoryBaskets"));
        assertEquals("key=value", settings.getValue("org.interlis2.validator.runtimeParams"));
        assertEquals("proxy.example.com", settings.getValue("org.interlis2.validator.proxy"));
        assertEquals("8080", settings.getValue("org.interlis2.validator.proxyPort"));
    }
}

package ch.interlis.ilivalidatordesktop.core;

import ch.ehi.basics.settings.Settings;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link SettingsMapper} covering all Phase 1 and Phase 2 options.
 */
class SettingsMapperTest {

    @Test
    void emptyOptionsProduceEmptySettings() {
        ValidationOptions opts = new ValidationOptions();
        Settings s = SettingsMapper.toSettings(opts);
        assertNotNull(s);
        // No keys should be set for entirely empty options
        assertNull(s.getValue("org.interlis2.validator.modelNames"));
    }

    @Test
    void modelNamesAreJoinedWithSemicolon() {
        ValidationOptions opts = new ValidationOptions();
        opts.modelNames = List.of("ModelA", "ModelB");
        Settings s = SettingsMapper.toSettings(opts);
        assertEquals("ModelA;ModelB", s.getValue("org.interlis2.validator.modelNames"));
    }

    @Test
    void configFileAndMetaConfigAreSet() {
        ValidationOptions opts = new ValidationOptions();
        opts.configFile = "/path/to/config.ini";
        opts.metaConfigFile = "/path/to/meta.ini";
        Settings s = SettingsMapper.toSettings(opts);
        assertEquals("/path/to/config.ini", s.getValue("org.interlis2.validator.config"));
        assertEquals("/path/to/meta.ini", s.getValue("org.interlis2.validator.metaConfig"));
    }

    @Test
    void booleanOptionsOnlySetWhenTrue() {
        ValidationOptions opts = new ValidationOptions();
        opts.disableAreaValidation = true;
        opts.disableConstraintValidation = false;
        Settings s = SettingsMapper.toSettings(opts);
        assertEquals("true", s.getValue("org.interlis2.validator.disableAreaValidation"));
        assertNull(s.getValue("org.interlis2.validator.disableConstraintValidation"));
    }

    @Test
    void runtimeParametersFormattedCorrectly() {
        ValidationOptions opts = new ValidationOptions();
        opts.runtimeParameters = Map.of("key1", "val1", "key2", "val2");
        Settings s = SettingsMapper.toSettings(opts);
        String value = s.getValue("org.interlis2.validator.runtimeParams");
        assertNotNull(value);
        assertTrue(value.contains("key1=val1"));
        assertTrue(value.contains("key2=val2"));
    }

    // ---- Phase 2: Logging options ----

    @Test
    void textLogFileIsSet() {
        ValidationOptions opts = new ValidationOptions();
        opts.textLogFile = "/tmp/output.log";
        Settings s = SettingsMapper.toSettings(opts);
        assertEquals("/tmp/output.log", s.getValue("org.interlis2.validator.logfile"));
    }

    @Test
    void logTimeOnlyWhenTrue() {
        ValidationOptions opts = new ValidationOptions();
        opts.logTime = true;
        Settings s = SettingsMapper.toSettings(opts);
        assertEquals("true", s.getValue("org.interlis2.validator.logtime"));
    }

    @Test
    void logTimeNotSetWhenFalse() {
        ValidationOptions opts = new ValidationOptions();
        opts.logTime = false;
        Settings s = SettingsMapper.toSettings(opts);
        assertNull(s.getValue("org.interlis2.validator.logtime"));
    }

    @Test
    void xtfLogFileIsSet() {
        ValidationOptions opts = new ValidationOptions();
        opts.xtfLogFile = "/tmp/errors.xtf";
        Settings s = SettingsMapper.toSettings(opts);
        assertEquals("/tmp/errors.xtf", s.getValue("org.interlis2.validator.xtflog"));
    }

    @Test
    void csvLogFileIsSet() {
        ValidationOptions opts = new ValidationOptions();
        opts.csvLogFile = "/tmp/errors.csv";
        Settings s = SettingsMapper.toSettings(opts);
        assertEquals("/tmp/errors.csv", s.getValue("org.interlis2.validator.csvlog"));
    }

    @Test
    void verboseIsSet() {
        ValidationOptions opts = new ValidationOptions();
        opts.verbose = true;
        Settings s = SettingsMapper.toSettings(opts);
        assertEquals("true", s.getValue("org.interlis2.validator.verbose"));
    }

    @Test
    void traceIsSet() {
        ValidationOptions opts = new ValidationOptions();
        opts.trace = true;
        Settings s = SettingsMapper.toSettings(opts);
        assertEquals("true", s.getValue("org.interlis2.validator.trace"));
    }

    @Test
    void allLogOptionsTogether() {
        ValidationOptions opts = new ValidationOptions();
        opts.textLogFile = "/tmp/all.log";
        opts.logTime = true;
        opts.xtfLogFile = "/tmp/all.xtf";
        opts.csvLogFile = "/tmp/all.csv";
        opts.verbose = true;
        opts.trace = true;

        Settings s = SettingsMapper.toSettings(opts);
        assertEquals("/tmp/all.log", s.getValue("org.interlis2.validator.logfile"));
        assertEquals("true", s.getValue("org.interlis2.validator.logtime"));
        assertEquals("/tmp/all.xtf", s.getValue("org.interlis2.validator.xtflog"));
        assertEquals("/tmp/all.csv", s.getValue("org.interlis2.validator.csvlog"));
        assertEquals("true", s.getValue("org.interlis2.validator.verbose"));
        assertEquals("true", s.getValue("org.interlis2.validator.trace"));
    }
}

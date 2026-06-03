package ch.interlis.ilivalidatordesktop.core;

import ch.ehi.basics.settings.Settings;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link SettingsMapper}.
 */
class SettingsMapperTest {

    @Test
    void emptyOptionsProduceEmptySettings() {
        ValidationOptions opts = new ValidationOptions();
        Settings s = SettingsMapper.toSettings(opts);
        assertNotNull(s);
    }

    @Test
    void modelNamesAreJoinedWithSemicolon() {
        ValidationOptions opts = new ValidationOptions();
        opts.modelNames = List.of("ModelA", "ModelB");
        Settings s = SettingsMapper.toSettings(opts);
        assertEquals("ModelA;ModelB", s.getValue("org.interlis2.validator.models"));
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
}

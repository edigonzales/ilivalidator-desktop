package ch.interlis.ilivalidatordesktop.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link ProfileRepository} and {@link ValidationProfile}.
 */
class ProfileRepositoryTest {

    @Test
    void saveAndLoadRoundTrip() {
        ValidationProfile profile = new ValidationProfile();
        profile.setName("TestProfile_" + System.currentTimeMillis());
        profile.setDescription("Test description");
        profile.setDisableAreaValidation(true);
        profile.setVerbose(true);
        profile.setTextLogFile("/tmp/test.log");

        ProfileRepository.save(profile);

        ValidationProfile loaded = ProfileRepository.load(profile.getName());
        assertNotNull(loaded);
        assertEquals(profile.getName(), loaded.getName());
        assertEquals("Test description", loaded.getDescription());
        assertTrue(loaded.isDisableAreaValidation());
        assertTrue(loaded.isVerbose());
        assertEquals("/tmp/test.log", loaded.getTextLogFile());

        // Cleanup
        ProfileRepository.delete(profile.getName());
    }

    @Test
    void listContainsSavedProfile() {
        String name = "ListTest_" + System.currentTimeMillis();
        ValidationProfile profile = new ValidationProfile();
        profile.setName(name);
        ProfileRepository.save(profile);

        assertTrue(ProfileRepository.list().contains(name));

        ProfileRepository.delete(name);
        assertFalse(ProfileRepository.list().contains(name));
    }
}

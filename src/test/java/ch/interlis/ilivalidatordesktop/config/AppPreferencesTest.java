package ch.interlis.ilivalidatordesktop.config;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link AppPreferences}.
 */
class AppPreferencesTest {

    @Test
    void repositoriesDefaultValue() {
        // Ensure default is as specified
        List<String> repos = AppPreferences.getRepositories();
        assertTrue(repos.contains("%ITF_DIR"));
        assertTrue(repos.contains("http://models.interlis.ch/"));
        assertTrue(repos.contains("%JAR_DIR/ilimodels"));
    }

    @Test
    void repositoriesRoundTrip() {
        List<String> original = AppPreferences.getRepositories();
        try {
            List<String> testRepos = List.of("/custom/repo", "http://example.com/models");
            AppPreferences.saveRepositories(testRepos);
            List<String> loaded = AppPreferences.getRepositories();
            assertEquals(testRepos, loaded);
        } finally {
            AppPreferences.saveRepositories(original);
        }
    }

    @Test
    void proxyRoundTrip() {
        String origHost = AppPreferences.getProxyHost();
        String origPort = AppPreferences.getProxyPort();
        try {
            AppPreferences.saveProxy("proxy.example.com", "8080");
            assertEquals("proxy.example.com", AppPreferences.getProxyHost());
            assertEquals("8080", AppPreferences.getProxyPort());
        } finally {
            AppPreferences.saveProxy(origHost, origPort);
        }
    }
}

package ch.interlis.ilivalidatordesktop.config;

import java.util.Arrays;
import java.util.List;
import java.util.prefs.Preferences;

/**
 * Application preferences backed by java.util.prefs.
 *
 * <p>Persists global settings across restarts:</p>
 * <ul>
 *   <li>Window size and position</li>
 *   <li>Model repositories (modeldir)</li>
 *   <li>Proxy host and port</li>
 *   <li>Plugin folder</li>
 *   <li>Last used directories for file choosers</li>
 * </ul>
 */
public class AppPreferences {

    private static final Preferences PREFS = Preferences.userNodeForPackage(AppPreferences.class);

    // Keys
    private static final String KEY_WINDOW_X = "window.x";
    private static final String KEY_WINDOW_Y = "window.y";
    private static final String KEY_WINDOW_WIDTH = "window.width";
    private static final String KEY_WINDOW_HEIGHT = "window.height";
    private static final String KEY_REPOSITORIES = "repositories";
    private static final String KEY_PROXY_HOST = "proxy.host";
    private static final String KEY_PROXY_PORT = "proxy.port";
    private static final String KEY_PLUGIN_FOLDER = "plugin.folder";
    private static final String KEY_LAST_DIR = "last.directory";

    // Default repositories per spec: %ITF_DIR;http://models.interlis.ch/;%JAR_DIR/ilimodels
    private static final String DEFAULT_REPOSITORIES = "%ITF_DIR;http://models.interlis.ch/;%JAR_DIR/ilimodels";

    private AppPreferences() {
        // utility class
    }

    // --- Window ---

    public static void saveWindowBounds(int x, int y, int width, int height) {
        PREFS.putInt(KEY_WINDOW_X, x);
        PREFS.putInt(KEY_WINDOW_Y, y);
        PREFS.putInt(KEY_WINDOW_WIDTH, width);
        PREFS.putInt(KEY_WINDOW_HEIGHT, height);
    }

    public static int getWindowX(int defaultValue) {
        return PREFS.getInt(KEY_WINDOW_X, defaultValue);
    }

    public static int getWindowY(int defaultValue) {
        return PREFS.getInt(KEY_WINDOW_Y, defaultValue);
    }

    public static int getWindowWidth(int defaultValue) {
        return PREFS.getInt(KEY_WINDOW_WIDTH, defaultValue);
    }

    public static int getWindowHeight(int defaultValue) {
        return PREFS.getInt(KEY_WINDOW_HEIGHT, defaultValue);
    }

    // --- Repositories ---

    public static void saveRepositories(List<String> repos) {
        PREFS.put(KEY_REPOSITORIES, String.join(";", repos));
    }

    public static List<String> getRepositories() {
        String value = PREFS.get(KEY_REPOSITORIES, DEFAULT_REPOSITORIES);
        if (value == null || value.isBlank()) {
            return Arrays.asList(DEFAULT_REPOSITORIES.split(";"));
        }
        return Arrays.asList(value.split(";"));
    }

    public static String getRepositoriesString() {
        return PREFS.get(KEY_REPOSITORIES, DEFAULT_REPOSITORIES);
    }

    // --- Proxy ---

    public static void saveProxy(String host, String port) {
        PREFS.put(KEY_PROXY_HOST, host != null ? host : "");
        PREFS.put(KEY_PROXY_PORT, port != null ? port : "");
    }

    public static String getProxyHost() {
        return PREFS.get(KEY_PROXY_HOST, "");
    }

    public static String getProxyPort() {
        return PREFS.get(KEY_PROXY_PORT, "");
    }

    // --- Plugin folder ---

    public static void savePluginFolder(String folder) {
        PREFS.put(KEY_PLUGIN_FOLDER, folder != null ? folder : "");
    }

    public static String getPluginFolder() {
        return PREFS.get(KEY_PLUGIN_FOLDER, "");
    }

    // --- Last directory ---

    public static void saveLastDirectory(String dir) {
        if (dir != null && !dir.isBlank()) {
            PREFS.put(KEY_LAST_DIR, dir);
        }
    }

    public static String getLastDirectory() {
        return PREFS.get(KEY_LAST_DIR, "");
    }

    // --- Reset ---

    public static void resetToDefaults() {
        PREFS.remove(KEY_REPOSITORIES);
        PREFS.remove(KEY_PROXY_HOST);
        PREFS.remove(KEY_PROXY_PORT);
        PREFS.remove(KEY_PLUGIN_FOLDER);
        // Keep window bounds and last directory
    }
}

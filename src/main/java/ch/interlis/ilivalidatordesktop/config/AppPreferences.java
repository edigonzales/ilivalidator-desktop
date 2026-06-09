package ch.interlis.ilivalidatordesktop.config;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.prefs.Preferences;

/**
 * Application preferences backed by java.util.prefs.
 *
 * <p>Persists global settings across restarts:</p>
 * <ul>
 *   <li>Window size and position</li>
 *   <li>Look &amp; Feel</li>
 *   <li>Remember window state</li>
 *   <li>Load last profile on startup</li>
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

    // Phase 5
    private static final String KEY_LOOK_AND_FEEL = "lookAndFeel";
    private static final String KEY_REMEMBER_WINDOW = "rememberWindow";
    private static final String KEY_LOAD_LAST_PROFILE = "loadLastProfile";
    private static final String KEY_LAST_PROFILE = "lastProfile";
    private static final String KEY_LAST_RULE_FILE = "lastRuleFile";
    private static final String KEY_RULE_FILES = "ruleFiles";

    // Phase 10: Worker-Prozess
    private static final String KEY_GROOVY_IN_PROCESS = "groovy.inProcess";
    private static final String KEY_WORKER_HEAP_MB = "worker.heapMb";
    private static final String KEY_WORKER_GC = "worker.gc";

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

    // --- Look & Feel ---

    public static void saveLookAndFeelIndex(int index) {
        PREFS.putInt(KEY_LOOK_AND_FEEL, index);
    }

    public static int getLookAndFeelIndex() {
        return PREFS.getInt(KEY_LOOK_AND_FEEL, 0); // 0 = FlatLaf Light
    }

    // --- General options ---

    public static void setRememberWindow(boolean value) {
        PREFS.putBoolean(KEY_REMEMBER_WINDOW, value);
    }

    public static boolean isRememberWindow() {
        return PREFS.getBoolean(KEY_REMEMBER_WINDOW, true);
    }

    public static void setLoadLastProfile(boolean value) {
        PREFS.putBoolean(KEY_LOAD_LAST_PROFILE, value);
    }

    public static boolean isLoadLastProfile() {
        return PREFS.getBoolean(KEY_LOAD_LAST_PROFILE, false);
    }

    public static void setLastProfile(String name) {
        PREFS.put(KEY_LAST_PROFILE, name != null ? name : "");
    }

    public static String getLastProfile() {
        return PREFS.get(KEY_LAST_PROFILE, "");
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

    // --- Last rule file ---

    public static void saveLastRuleFile(String path) {
        PREFS.put(KEY_LAST_RULE_FILE, path != null ? path : "");
    }

    public static String getLastRuleFile() {
        return PREFS.get(KEY_LAST_RULE_FILE, "");
    }

    // --- Rule files (multiple, persisted as JSON) ---

    private static final Gson GSON = new Gson();
    private static final Type RULE_FILES_TYPE = new TypeToken<List<RuleFileEntry>>() {}.getType();

    public static void saveRuleFiles(List<RuleFileEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            PREFS.remove(KEY_RULE_FILES);
            return;
        }
        PREFS.put(KEY_RULE_FILES, GSON.toJson(entries));
    }

    public static List<RuleFileEntry> getRuleFiles() {
        String json = PREFS.get(KEY_RULE_FILES, "");
        if (json.isBlank()) {
            // Migration: if old lastRuleFile exists, create a single entry
            String legacyPath = getLastRuleFile();
            if (!legacyPath.isBlank()) {
                RuleFileEntry entry = RuleFileEntry.of(legacyPath);
                entry.setTrusted(true); // existing user already trusts it
                List<RuleFileEntry> list = new ArrayList<>();
                list.add(entry);
                saveRuleFiles(list);
        PREFS.remove(KEY_LAST_RULE_FILE);
        PREFS.remove(KEY_RULE_FILES);
                return list;
            }
            return new ArrayList<>();
        }
        List<RuleFileEntry> entries = GSON.fromJson(json, RULE_FILES_TYPE);
        return entries != null ? entries : new ArrayList<>();
    }

    // --- Worker-Prozess (Phase 10) ---

    public static boolean isGroovyInProcess() {
        return PREFS.getBoolean(KEY_GROOVY_IN_PROCESS, false);
    }

    public static void setGroovyInProcess(boolean inProcess) {
        PREFS.putBoolean(KEY_GROOVY_IN_PROCESS, inProcess);
    }

    public static int getWorkerHeapMb() {
        return PREFS.getInt(KEY_WORKER_HEAP_MB, 0); // 0 = use computed default
    }

    public static void setWorkerHeapMb(int mb) {
        if (mb > 0) {
            PREFS.putInt(KEY_WORKER_HEAP_MB, mb);
        } else {
            PREFS.remove(KEY_WORKER_HEAP_MB);
        }
    }

    public static String getWorkerGc() {
        return PREFS.get(KEY_WORKER_GC, "G1GC");
    }

    public static void setWorkerGc(String gc) {
        if (gc != null && !gc.isBlank() && !gc.equals("G1GC")) {
            PREFS.put(KEY_WORKER_GC, gc);
        } else {
            PREFS.remove(KEY_WORKER_GC);
        }
    }

    // --- Reset ---

    public static void resetToDefaults() {
        PREFS.remove(KEY_REPOSITORIES);
        PREFS.remove(KEY_PROXY_HOST);
        PREFS.remove(KEY_PROXY_PORT);
        PREFS.remove(KEY_PLUGIN_FOLDER);
        PREFS.remove(KEY_LOOK_AND_FEEL);
        PREFS.remove(KEY_REMEMBER_WINDOW);
        PREFS.remove(KEY_LOAD_LAST_PROFILE);
        PREFS.remove(KEY_LAST_RULE_FILE);
        PREFS.remove(KEY_GROOVY_IN_PROCESS);
        PREFS.remove(KEY_WORKER_HEAP_MB);
        PREFS.remove(KEY_WORKER_GC);
        // Keep window bounds and last directory/profile name
    }
}

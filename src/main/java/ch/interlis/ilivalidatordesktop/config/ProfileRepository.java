package ch.interlis.ilivalidatordesktop.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Repository for saving and loading validation profiles as JSON files.
 *
 * <p>Profiles are stored in {@code ~/.ilivalidator-desktop/profiles/}.</p>
 */
public class ProfileRepository {

    private static final Gson GSON = new GsonBuilder()
        .setPrettyPrinting()
        .create();

    private static final Path PROFILES_DIR = Path.of(
        System.getProperty("user.home"), ".ilivalidator-desktop", "profiles"
    );

    private ProfileRepository() {
        // utility class
    }

    private static Path getProfilesDir() {
        try {
            Files.createDirectories(PROFILES_DIR);
        } catch (IOException e) {
            throw new RuntimeException("Cannot create profiles directory: " + PROFILES_DIR, e);
        }
        return PROFILES_DIR;
    }

    private static Path toFilePath(String profileName) {
        String safeName = profileName.replaceAll("[^a-zA-Z0-9\\-_.]", "_");
        return getProfilesDir().resolve(safeName + ".json");
    }

    /**
     * Saves a profile to JSON.
     */
    public static void save(ValidationProfile profile) {
        if (profile.getName() == null || profile.getName().isBlank()) {
            throw new IllegalArgumentException("Profile name required");
        }
        profile.setUpdatedAt(System.currentTimeMillis());
        Path file = toFilePath(profile.getName());
        try {
            Files.writeString(file, GSON.toJson(profile));
        } catch (IOException e) {
            throw new RuntimeException("Failed to save profile: " + file, e);
        }
    }

    /**
     * Loads a profile by name.
     */
    public static ValidationProfile load(String profileName) {
        Path file = toFilePath(profileName);
        if (!Files.exists(file)) {
            return null;
        }
        try {
            return GSON.fromJson(Files.readString(file), ValidationProfile.class);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load profile: " + file, e);
        }
    }

    /**
     * Lists all saved profile names.
     */
    public static List<String> list() {
        Path dir = getProfilesDir();
        try (Stream<Path> stream = Files.list(dir)) {
            return stream
                .filter(p -> p.toString().endsWith(".json"))
                .map(p -> p.getFileName().toString().replace(".json", ""))
                .sorted()
                .collect(Collectors.toList());
        } catch (IOException e) {
            return new ArrayList<>();
        }
    }

    /**
     * Deletes a profile.
     */
    public static void delete(String profileName) {
        Path file = toFilePath(profileName);
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            throw new RuntimeException("Failed to delete profile: " + file, e);
        }
    }
}

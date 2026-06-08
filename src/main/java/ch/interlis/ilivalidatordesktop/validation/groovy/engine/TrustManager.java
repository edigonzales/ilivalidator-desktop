package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.ilivalidatordesktop.config.RuleFileEntry;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class TrustManager {

    private TrustManager() {}

    public static String computeContentHash(Path file) {
        try {
            byte[] content = Files.readAllBytes(file);
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(content);
            return HexFormat.of().formatHex(hash);
        } catch (IOException | NoSuchAlgorithmException e) {
            return null;
        }
    }

    public static boolean isTrusted(RuleFileEntry entry) {
        if (entry == null || !entry.isTrusted()) {
            return false;
        }
        Path path = entry.toPath();
        if (path == null) {
            return false;
        }
        String currentHash = computeContentHash(path);
        if (currentHash == null) {
            return false; // file not readable
        }
        String storedHash = entry.getContentHash();
        return currentHash.equals(storedHash);
    }

    public static boolean isUntrustedOrChanged(RuleFileEntry entry) {
        return !isTrusted(entry);
    }

    public static void trust(RuleFileEntry entry, Path file) {
        if (entry == null) return;
        String hash = computeContentHash(file);
        entry.setTrusted(true);
        entry.setContentHash(hash);
    }

    public static void revoke(RuleFileEntry entry) {
        if (entry == null) return;
        entry.setTrusted(false);
        entry.setContentHash(null);
    }
}

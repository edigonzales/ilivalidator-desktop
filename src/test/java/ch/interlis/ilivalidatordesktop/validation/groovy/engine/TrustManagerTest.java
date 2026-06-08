package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.ilivalidatordesktop.config.RuleFileEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TrustManagerTest {

    @TempDir
    Path tempDir;

    @Test
    void computeContentHash_returnsSha256() throws Exception {
        Path file = tempDir.resolve("test.groovy");
        Files.writeString(file, "rules { mandatory('test') { on 'M.T.C' message 'test' check { self -> true } } }");

        String hash = TrustManager.computeContentHash(file);
        assertNotNull(hash);
        assertEquals(64, hash.length()); // SHA-256 = 64 hex chars
    }

    @Test
    void isTrusted_returnsTrueWhenHashMatches() throws Exception {
        Path file = tempDir.resolve("trusted.groovy");
        Files.writeString(file, "rules {}");

        RuleFileEntry entry = RuleFileEntry.of(file.toString());
        TrustManager.trust(entry, file);

        assertTrue(TrustManager.isTrusted(entry));
        assertTrue(entry.isTrusted());
        assertNotNull(entry.getContentHash());
    }

    @Test
    void isTrusted_returnsFalseWhenContentChanged() throws Exception {
        Path file = tempDir.resolve("changed.groovy");
        Files.writeString(file, "original content");

        RuleFileEntry entry = RuleFileEntry.of(file.toString());
        TrustManager.trust(entry, file);
        assertTrue(TrustManager.isTrusted(entry));

        Files.writeString(file, "modified content");
        assertFalse(TrustManager.isTrusted(entry));
    }

    @Test
    void isTrusted_returnsFalseForNewEntry() {
        RuleFileEntry entry = RuleFileEntry.of("/nonexistent/path.groovy");
        assertFalse(TrustManager.isTrusted(entry));
    }

    @Test
    void isUntrustedOrChanged_returnsTrueForUntrustedEntry() {
        RuleFileEntry entry = RuleFileEntry.of("/some/path.groovy");
        entry.setTrusted(false);
        assertTrue(TrustManager.isUntrustedOrChanged(entry));
    }

    @Test
    void revoke_clearsTrust() throws Exception {
        Path file = tempDir.resolve("revoke.groovy");
        Files.writeString(file, "rules {}");

        RuleFileEntry entry = RuleFileEntry.of(file.toString());
        TrustManager.trust(entry, file);
        assertTrue(TrustManager.isTrusted(entry));

        TrustManager.revoke(entry);
        assertFalse(entry.isTrusted());
        assertNull(entry.getContentHash());
    }

    @Test
    void computeContentHash_returnsNullForNonexistentFile() {
        String hash = TrustManager.computeContentHash(Path.of("/nonexistent/file.groovy"));
        assertNull(hash);
    }

    @Test
    void isTrusted_returnsFalseForNonexistentFile() {
        RuleFileEntry entry = RuleFileEntry.of("/nonexistent/file.groovy");
        entry.setTrusted(true);
        entry.setContentHash("abc");
        assertFalse(TrustManager.isTrusted(entry));
    }
}

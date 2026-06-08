package ch.interlis.ilivalidatordesktop.config;

import java.nio.file.Path;
import java.util.Objects;

public class RuleFileEntry {
    private String path;
    private boolean enabled;
    private boolean trusted;
    private String contentHash;

    public RuleFileEntry() {
        this.enabled = true;
    }

    public RuleFileEntry(String path, boolean enabled, boolean trusted, String contentHash) {
        this.path = path;
        this.enabled = enabled;
        this.trusted = trusted;
        this.contentHash = contentHash;
    }

    public static RuleFileEntry of(String path) {
        RuleFileEntry entry = new RuleFileEntry();
        entry.setPath(path);
        return entry;
    }

    public Path toPath() {
        return path != null ? Path.of(path) : null;
    }

    public String getPath() { return path; }
    public void setPath(String path) { this.path = path; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public boolean isTrusted() { return trusted; }
    public void setTrusted(boolean trusted) { this.trusted = trusted; }

    public String getContentHash() { return contentHash; }
    public void setContentHash(String contentHash) { this.contentHash = contentHash; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RuleFileEntry that)) return false;
        return enabled == that.enabled && trusted == that.trusted
            && Objects.equals(path, that.path)
            && Objects.equals(contentHash, that.contentHash);
    }

    @Override
    public int hashCode() {
        return Objects.hash(path, enabled, trusted, contentHash);
    }

    @Override
    public String toString() {
        return "RuleFileEntry{path='" + path + "', enabled=" + enabled + '}';
    }
}

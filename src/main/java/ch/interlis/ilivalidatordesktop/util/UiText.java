package ch.interlis.ilivalidatordesktop.util;

import java.util.Locale;
import java.util.ResourceBundle;

/**
 * Centralized text/i18n utility.
 *
 * <p>Deutsch ist initiale UI-Sprache (Spec 7.3).
 * English translation prepared via ResourceBundle fallback.</p>
 */
public final class UiText {

    private static final ResourceBundle BUNDLE;

    static {
        // Default to German; fallback to English if German file missing
        Locale locale = Locale.getDefault();
        if (!locale.getLanguage().equals(Locale.GERMAN.getLanguage())) {
            locale = Locale.GERMAN; // force German per spec for now
        }
        BUNDLE = ResourceBundle.getBundle("ch.interlis.ilivalidatordesktop.messages", locale);
    }

    private UiText() {
        // utility class
    }

    public static String get(String key) {
        return BUNDLE.getString(key);
    }
}

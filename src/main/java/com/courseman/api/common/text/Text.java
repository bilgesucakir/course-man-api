package com.courseman.api.common.text;

import java.util.Locale;

/** Small input clean-up helpers for DTOs. */
public final class Text {

    private Text() {
    }

    /** Trim and lower-case (Locale.ROOT, so the Turkish dotless i rule does not apply). Null stays null. */
    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    public static String trim(String value) {
        return value == null ? null : value.trim();
    }

    /** Trimmed, or null when empty. */
    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }
}

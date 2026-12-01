package com.afterclass;

import java.util.prefs.Preferences;

/** Lightweight local prefs for login convenience (no server session token). */
public final class SessionPrefs {

    private static final Preferences PREFS = Preferences.userRoot().node("com/afterclass");
    private static final String KEY_REMEMBER = "remember_username";
    private static final String KEY_USERNAME = "saved_username";

    private SessionPrefs() {
    }

    public static boolean rememberEnabled() {
        return PREFS.getBoolean(KEY_REMEMBER, false);
    }

    public static String savedUsername() {
        return PREFS.get(KEY_USERNAME, "");
    }

    public static void saveLogin(String username, boolean remember) {
        PREFS.putBoolean(KEY_REMEMBER, remember);
        if (remember && username != null && !username.isBlank()) {
            PREFS.put(KEY_USERNAME, username.trim());
        } else {
            PREFS.remove(KEY_USERNAME);
        }
    }

    public static void clear() {
        PREFS.remove(KEY_USERNAME);
        PREFS.putBoolean(KEY_REMEMBER, false);
    }
}

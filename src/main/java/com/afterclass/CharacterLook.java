package com.afterclass;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Session + DB persistence for the user's currently equipped character parts. */
public final class CharacterLook {

    public static final String[] PARTS = {
            "hair", "eyes", "mouth", "pants", "shirt", "shoes", "hand", "body"
    };

    private static final Map<String, String> equipped = new LinkedHashMap<>();

    static {
        clear();
    }

    private CharacterLook() {
    }

    public static void clear() {
        equipped.clear();
        for (String part : PARTS) {
            equipped.put(part, "");
        }
    }

    public static Map<String, String> parts() {
        return Map.copyOf(equipped);
    }

    public static String part(String key) {
        return equipped.getOrDefault(key, "");
    }

    public static void setPart(String key, String fileName) {
        if (!equipped.containsKey(key)) {
            return;
        }
        equipped.put(key, fileName == null ? "" : fileName);
    }

    public static void setAll(Map<String, String> parts) {
        for (String part : PARTS) {
            String value = parts == null ? "" : parts.getOrDefault(part, "");
            equipped.put(part, value == null ? "" : value);
        }
    }

    /** Loads equipped parts for a user without changing the session look. */
    public static Map<String, String> partsForUser(int userId) {
        Map<String, String> parts = new LinkedHashMap<>();
        for (String part : PARTS) {
            parts.put(part, "");
        }
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement(
                        "SELECT equipped_look FROM users WHERE id = ?")) {
            select.setInt(1, userId);
            try (ResultSet rows = select.executeQuery()) {
                if (!rows.next()) {
                    return Map.copyOf(parts);
                }
                String json = rows.getString("equipped_look");
                if (json == null || json.isBlank()) {
                    return Map.copyOf(parts);
                }
                Type type = new TypeToken<Map<String, String>>() {
                }.getType();
                Map<String, String> loaded = new Gson().fromJson(json, type);
                if (loaded != null) {
                    for (String part : PARTS) {
                        String value = loaded.getOrDefault(part, "");
                        parts.put(part, value == null ? "" : value);
                    }
                }
            }
        } catch (SQLException | RuntimeException ignored) {
            return Map.copyOf(parts);
        }
        java.util.Set<String> owned = ShopInventory.ownedKeys(userId);
        for (String part : PARTS) {
            String fileName = parts.getOrDefault(part, "");
            if (fileName == null || fileName.isBlank()) {
                continue;
            }
            if (CharacterAssets.resolveEquippableFile(part, fileName, owned) == null) {
                parts.put(part, "");
            }
        }
        return Map.copyOf(parts);
    }

    public static void loadForUser(int userId) {
        clear();
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement(
                        "SELECT equipped_look FROM users WHERE id = ?")) {
            select.setInt(1, userId);
            try (ResultSet rows = select.executeQuery()) {
                if (!rows.next()) {
                    return;
                }
                String json = rows.getString("equipped_look");
                if (json == null || json.isBlank()) {
                    return;
                }
                Type type = new TypeToken<Map<String, String>>() {
                }.getType();
                Map<String, String> loaded = new Gson().fromJson(json, type);
                setAll(loaded);
                stripUnowned(userId);
            }
        } catch (SQLException | RuntimeException ignored) {
            clear();
        }
    }

    /** Drops paid parts the user no longer owns so chrome shows free/owned only. */
    public static void stripUnowned(int userId) {
        boolean changed = false;
        java.util.Set<String> owned = ShopInventory.ownedKeys(userId);
        for (String part : PARTS) {
            String fileName = equipped.getOrDefault(part, "");
            if (fileName == null || fileName.isBlank()) {
                continue;
            }
            if (CharacterAssets.resolveEquippableFile(part, fileName, owned) == null) {
                equipped.put(part, "");
                changed = true;
            }
        }
        if (changed) {
            saveForCurrentUser();
        }
    }

    public static void saveForCurrentUser() {
        User user = User.current();
        if (user == null) {
            return;
        }
        try (Connection connection = Database.connect();
                PreparedStatement update = connection.prepareStatement(
                        "UPDATE users SET equipped_look = ? WHERE id = ?")) {
            update.setString(1, new Gson().toJson(equipped));
            update.setInt(2, user.getId());
            update.executeUpdate();
        } catch (SQLException ignored) {
            // Keep session look even if save fails.
        }
    }
}

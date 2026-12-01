package com.afterclass;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Outfit {

    private final int id;
    private final String name;
    private final Map<String, String> parts;
    private final String slotsText;

    public Outfit(int id, String name, Map<String, String> parts, String slotsText) {
        this.id = id;
        this.name = name;
        this.parts = parts;
        this.slotsText = slotsText;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Map<String, String> getParts() {
        return parts;
    }

    public String getSlotsText() {
        return slotsText;
    }

    @Override
    public String toString() {
        return name;
    }

    public static String save(int userId, String name, Map<String, String> parts, String slotsText) {
        String label = name == null ? "" : name.trim();
        if (label.isEmpty()) {
            return "Enter a name for this look.";
        }
        if (label.length() > 80) {
            return "Use a name with 80 characters or fewer.";
        }
        try (Connection connection = Database.connect()) {
            try (PreparedStatement update = connection.prepareStatement("""
                    UPDATE outfits SET
                        hair = ?, eyes = ?, nose = ?, mouth = ?,
                        shirt = ?, pants = ?, shoes = ?, hand = ?, body = ?,
                        slots_text = ?
                    WHERE user_id = ? AND name = ?
                    """)) {
                bindParts(update, parts);
                update.setString(10, slotsText);
                update.setInt(11, userId);
                update.setString(12, label);
                if (update.executeUpdate() > 0) {
                    return "Updated look \"" + label + "\".";
                }
            }
            try (PreparedStatement insert = connection.prepareStatement("""
                    INSERT INTO outfits
                        (user_id, name, hair, eyes, nose, mouth, shirt, pants, shoes, hand, body, slots_text)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """)) {
                insert.setInt(1, userId);
                insert.setString(2, label);
                insert.setString(3, value(parts, "hair"));
                insert.setString(4, value(parts, "eyes"));
                insert.setString(5, value(parts, "nose"));
                insert.setString(6, value(parts, "mouth"));
                insert.setString(7, value(parts, "shirt"));
                insert.setString(8, value(parts, "pants"));
                insert.setString(9, value(parts, "shoes"));
                insert.setString(10, value(parts, "hand"));
                insert.setString(11, value(parts, "body"));
                insert.setString(12, slotsText);
                insert.executeUpdate();
            }
        } catch (SQLException ex) {
            return Database.explain(ex);
        }
        return "Saved look \"" + label + "\".";
    }

    public static Outfit findByName(int userId, String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String label = name.trim();
        for (Outfit outfit : listFor(userId)) {
            if (outfit.getName().equalsIgnoreCase(label)) {
                return outfit;
            }
        }
        return null;
    }

    public static List<Outfit> listFor(int userId) {
        List<Outfit> outfits = new ArrayList<>();
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement("""
                        SELECT id, name, hair, eyes, nose, mouth, shirt, pants, shoes, hand, body, slots_text
                        FROM outfits
                        WHERE user_id = ?
                        ORDER BY name
                        """)) {
            select.setInt(1, userId);
            try (ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    Map<String, String> parts = new LinkedHashMap<>();
                    parts.put("hair", rows.getString("hair"));
                    parts.put("eyes", rows.getString("eyes"));
                    parts.put("nose", rows.getString("nose"));
                    parts.put("mouth", rows.getString("mouth"));
                    parts.put("shirt", rows.getString("shirt"));
                    parts.put("pants", rows.getString("pants"));
                    parts.put("shoes", rows.getString("shoes"));
                    parts.put("hand", rows.getString("hand"));
                    parts.put("body", rows.getString("body"));
                    outfits.add(new Outfit(
                            rows.getInt("id"),
                            rows.getString("name"),
                            parts,
                            rows.getString("slots_text")));
                }
            }
        } catch (SQLException ex) {
            return List.of();
        }
        return outfits;
    }

    public static String delete(int userId, int outfitId) {
        try (Connection connection = Database.connect();
                PreparedStatement delete = connection.prepareStatement(
                        "DELETE FROM outfits WHERE id = ? AND user_id = ?")) {
            delete.setInt(1, outfitId);
            delete.setInt(2, userId);
            if (delete.executeUpdate() == 0) {
                return "That look was not found.";
            }
        } catch (SQLException ex) {
            return Database.explain(ex);
        }
        return "Look deleted.";
    }

    private static void bindParts(PreparedStatement statement, Map<String, String> parts) throws SQLException {
        statement.setString(1, value(parts, "hair"));
        statement.setString(2, value(parts, "eyes"));
        statement.setString(3, value(parts, "nose"));
        statement.setString(4, value(parts, "mouth"));
        statement.setString(5, value(parts, "shirt"));
        statement.setString(6, value(parts, "pants"));
        statement.setString(7, value(parts, "shoes"));
        statement.setString(8, value(parts, "hand"));
        statement.setString(9, value(parts, "body"));
    }

    private static String value(Map<String, String> parts, String key) {
        String value = parts.get(key);
        return value == null ? "" : value;
    }
}

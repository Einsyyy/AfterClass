package com.afterclass;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ShopInventory {

    public record Transaction(
            String itemKey,
            String itemLabel,
            String itemType,
            int pointsSpent,
            Timestamp boughtAt) {
    }

    private static int cachedUserId = -1;
    private static Set<String> cachedKeys;

    private ShopInventory() {
    }

    /** Drop the session cache after a purchase or logout. */
    public static void invalidateOwned(int userId) {
        if (cachedUserId == userId) {
            cachedUserId = -1;
            cachedKeys = null;
        }
    }

    /** Keep the login cache current after a purchase so the shop does not query again. */
    private static void rememberOwned(int userId, List<String> keys) {
        if (cachedUserId != userId || cachedKeys == null) {
            ownedKeys(userId);
        }
        if (cachedUserId == userId && cachedKeys != null) {
            cachedKeys.addAll(keys);
        }
    }

    public static boolean owns(int userId, String assetKey) {
        return ownedKeys(userId).contains(assetKey);
    }

    public static Set<String> ownedKeys(int userId) {
        if (cachedUserId == userId && cachedKeys != null) {
            return cachedKeys;
        }
        Set<String> keys = new HashSet<>();
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement(
                        "SELECT asset_key FROM owned_assets WHERE user_id = ?")) {
            select.setInt(1, userId);
            try (ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    keys.add(rows.getString("asset_key"));
                }
            }
        } catch (SQLException ignored) {
            return keys;
        }
        cachedUserId = userId;
        cachedKeys = keys;
        return keys;
    }

    public static String buyIndividual(int userId, CharacterAssets.AssetItem item) {
        if (item == null) {
            return "Choose an item first.";
        }
        if (owns(userId, item.relativeKey())) {
            return "You already own that item.";
        }
        return purchase(userId, item.relativeKey(), item.label(), "individual", CharacterAssets.INDIVIDUAL_PRICE,
                List.of(item.relativeKey()));
    }

    private static String purchase(
            int userId,
            String primaryKey,
            String label,
            String type,
            int price,
            List<String> unlockKeys) {
        try (Connection connection = Database.connect()) {
            connection.setAutoCommit(false);
            try {
                int points;
                try (PreparedStatement select = connection.prepareStatement(
                        "SELECT points FROM users WHERE id = ? FOR UPDATE")) {
                    select.setInt(1, userId);
                    try (ResultSet rows = select.executeQuery()) {
                        if (!rows.next()) {
                            connection.rollback();
                            return "User not found.";
                        }
                        points = rows.getInt("points");
                    }
                }
                if (points < price) {
                    connection.rollback();
                    PlayerSession.setPoints(points);
                    return "Not enough points. Need " + price + ", you have " + points + ".";
                }
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE users SET points = points - ? WHERE id = ?")) {
                    update.setInt(1, price);
                    update.setInt(2, userId);
                    update.executeUpdate();
                }
                try (PreparedStatement insert = connection.prepareStatement(
                        "INSERT INTO owned_assets (user_id, asset_key) VALUES (?, ?) ON CONFLICT DO NOTHING")) {
                    for (String key : unlockKeys) {
                        insert.setInt(1, userId);
                        insert.setString(2, key);
                        insert.addBatch();
                    }
                    insert.executeBatch();
                }
                try (PreparedStatement insert = connection.prepareStatement("""
                        INSERT INTO shop_transactions (user_id, item_key, item_label, item_type, points_spent)
                        VALUES (?, ?, ?, ?, ?)
                        """)) {
                    insert.setInt(1, userId);
                    insert.setString(2, primaryKey);
                    insert.setString(3, label);
                    insert.setString(4, type);
                    insert.setInt(5, price);
                    insert.executeUpdate();
                }
                connection.commit();
                rememberOwned(userId, unlockKeys);
                PlayerSession.setPoints(points - price);
                return "Purchased \"" + label + "\" for " + price + " points.";
            } catch (SQLException ex) {
                connection.rollback();
                return Database.explain(ex);
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            return Database.explain(ex);
        }
    }

    public static List<Transaction> transactions(int userId) throws SQLException {
        List<Transaction> rows = new ArrayList<>();
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement("""
                        SELECT item_key, item_label, item_type, points_spent, bought_at
                        FROM shop_transactions
                        WHERE user_id = ?
                        ORDER BY bought_at DESC, id DESC
                        """)) {
            select.setInt(1, userId);
            try (ResultSet result = select.executeQuery()) {
                while (result.next()) {
                    rows.add(new Transaction(
                            result.getString("item_key"),
                            result.getString("item_label"),
                            result.getString("item_type"),
                            result.getInt("points_spent"),
                            result.getTimestamp("bought_at")));
                }
            }
        }
        return rows;
    }

    public static String formatTime(Timestamp timestamp) {
        if (timestamp == null) {
            return "";
        }
        return timestamp.toLocalDateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }
}

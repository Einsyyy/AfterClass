package com.afterclass;

import java.sql.SQLException;

/** Points, owned items, and look loaded once at login and kept for the session. */
public final class PlayerSession {

    private static int points;

    private PlayerSession() {
    }

    public static void load(int userId) throws SQLException {
        CharacterLook.loadForUser(userId);
        ShopInventory.ownedKeys(userId);
        points = CampaignProgress.getPoints(userId);
    }

    public static void reset(int startingPoints) {
        points = Math.max(0, startingPoints);
    }

    public static void clear() {
        points = 0;
    }

    public static int points() {
        return points;
    }

    public static void setPoints(int value) {
        points = Math.max(0, value);
    }

    public static void addPoints(int delta) {
        points = Math.max(0, points + delta);
    }
}

package com.afterclass;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public final class PvpHistory {

    private static final Gson GSON = new Gson();

    public record AnsweredItem(String questionText, String userAnswer, String correctAnswer, boolean correct) {
        public AnsweredItem {
            questionText = questionText == null ? "" : questionText;
            userAnswer = userAnswer == null ? "" : userAnswer;
            correctAnswer = correctAnswer == null ? "" : correctAnswer;
        }
    }

    public record TopEntry(String username, int points) {
    }

    public record CreatedRecord(
            int id,
            String quizName,
            List<TopEntry> top3,
            List<AnsweredItem> questions,
            Timestamp createdAt) {
    }

    public record PlayRecord(
            int id,
            String quizName,
            int score,
            int placement,
            int playerCount,
            List<AnsweredItem> answers,
            Timestamp playedAt) {
    }

    private PvpHistory() {
    }

    public static void recordCreated(
            int hostUserId,
            String quizName,
            List<TopEntry> top3,
            List<AnsweredItem> questions) {
        try (Connection connection = Database.connect();
                PreparedStatement insert = connection.prepareStatement("""
                        INSERT INTO pvp_created_history (user_id, quiz_name, top3_json, questions_json)
                        VALUES (?, ?, ?, ?)
                        """)) {
            insert.setInt(1, hostUserId);
            insert.setString(2, quizName == null ? "PVP Quiz" : quizName);
            insert.setString(3, GSON.toJson(top3 == null ? List.of() : top3));
            insert.setString(4, GSON.toJson(questions == null ? List.of() : questions));
            insert.executeUpdate();
        } catch (SQLException ignored) {
            // History is secondary.
        }
    }

    public static void recordPlay(
            int userId,
            String quizName,
            int score,
            int placement,
            int playerCount,
            List<AnsweredItem> answers) {
        try (Connection connection = Database.connect();
                PreparedStatement insert = connection.prepareStatement("""
                        INSERT INTO pvp_history
                            (user_id, quiz_name, score, placement, player_count, details_json)
                        VALUES (?, ?, ?, ?, ?, ?)
                        """)) {
            insert.setInt(1, userId);
            insert.setString(2, quizName == null ? "PVP Quiz" : quizName);
            insert.setInt(3, score);
            insert.setInt(4, placement);
            insert.setInt(5, playerCount);
            insert.setString(6, GSON.toJson(answers == null ? List.of() : answers));
            insert.executeUpdate();
        } catch (SQLException ignored) {
            // History is secondary.
        }
    }

    public static List<CreatedRecord> listCreated(int userId) throws SQLException {
        List<CreatedRecord> records = new ArrayList<>();
        Type topType = new TypeToken<List<TopEntry>>() {
        }.getType();
        Type qType = new TypeToken<List<AnsweredItem>>() {
        }.getType();
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement("""
                        SELECT id, quiz_name, top3_json, questions_json, created_at
                        FROM pvp_created_history
                        WHERE user_id = ?
                        ORDER BY created_at DESC, id DESC
                        """)) {
            select.setInt(1, userId);
            try (ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    List<TopEntry> top3 = GSON.fromJson(rows.getString("top3_json"), topType);
                    List<AnsweredItem> questions = GSON.fromJson(rows.getString("questions_json"), qType);
                    records.add(new CreatedRecord(
                            rows.getInt("id"),
                            rows.getString("quiz_name"),
                            top3 == null ? List.of() : top3,
                            questions == null ? List.of() : questions,
                            rows.getTimestamp("created_at")));
                }
            }
        }
        return records;
    }

    public static List<PlayRecord> listPlayed(int userId) throws SQLException {
        List<PlayRecord> records = new ArrayList<>();
        Type type = new TypeToken<List<AnsweredItem>>() {
        }.getType();
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement("""
                        SELECT id, quiz_name, score, placement, player_count, details_json, played_at
                        FROM pvp_history
                        WHERE user_id = ?
                        ORDER BY played_at DESC, id DESC
                        """)) {
            select.setInt(1, userId);
            try (ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    String details = rows.getString("details_json");
                    List<AnsweredItem> answers = details == null || details.isBlank()
                            ? List.of()
                            : GSON.fromJson(details, type);
                    if (answers == null) {
                        answers = List.of();
                    }
                    records.add(new PlayRecord(
                            rows.getInt("id"),
                            rows.getString("quiz_name"),
                            rows.getInt("score"),
                            rows.getInt("placement"),
                            rows.getInt("player_count"),
                            answers,
                            rows.getTimestamp("played_at")));
                }
            }
        }
        return records;
    }

    public static String formatPlayedAt(Timestamp timestamp) {
        if (timestamp == null) {
            return "";
        }
        return timestamp.toLocalDateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

    public static String placementLabel(int placement) {
        if (placement == 1) {
            return "1st";
        }
        if (placement == 2) {
            return "2nd";
        }
        if (placement == 3) {
            return "3rd";
        }
        return placement + "th";
    }
}

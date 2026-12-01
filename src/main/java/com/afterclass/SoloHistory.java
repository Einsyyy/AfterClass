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

public final class SoloHistory {

    public record AnsweredItem(String questionText, String userAnswer, String correctAnswer, boolean correct) {
        public AnsweredItem {
            questionText = questionText == null ? "" : questionText;
            userAnswer = userAnswer == null ? "" : userAnswer;
            correctAnswer = correctAnswer == null ? "" : correctAnswer;
        }
    }

    public record PlayRecord(
            int id,
            String quizName,
            int score,
            int total,
            List<AnsweredItem> answers,
            Timestamp playedAt) {
    }

    private SoloHistory() {
    }

    public static void recordPlay(int userId, String quizName, int score, int total, List<AnsweredItem> answers) {
        String json = new Gson().toJson(answers == null ? List.of() : answers);
        try (Connection connection = Database.connect();
                PreparedStatement insert = connection.prepareStatement("""
                        INSERT INTO solo_history (user_id, quiz_name, score, total, details_json)
                        VALUES (?, ?, ?, ?, ?)
                        """)) {
            insert.setInt(1, userId);
            insert.setString(2, quizName == null ? "" : quizName);
            insert.setInt(3, score);
            insert.setInt(4, total);
            insert.setString(5, json);
            insert.executeUpdate();
        } catch (SQLException ignored) {
            // History is secondary to finishing the quiz.
        }
    }

    public static List<PlayRecord> listFor(int userId) throws SQLException {
        List<PlayRecord> records = new ArrayList<>();
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement("""
                        SELECT id, quiz_name, score, total, details_json, played_at
                        FROM solo_history
                        WHERE user_id = ?
                        ORDER BY played_at DESC, id DESC
                        """)) {
            select.setInt(1, userId);
            try (ResultSet rows = select.executeQuery()) {
                Type type = new TypeToken<List<AnsweredItem>>() {
                }.getType();
                while (rows.next()) {
                    List<AnsweredItem> answers = new Gson().fromJson(rows.getString("details_json"), type);
                    if (answers == null) {
                        answers = List.of();
                    }
                    records.add(new PlayRecord(
                            rows.getInt("id"),
                            rows.getString("quiz_name"),
                            rows.getInt("score"),
                            rows.getInt("total"),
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
}

package com.afterclass;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CampaignProgress {

    public record CorrectAnswer(
            String subjectFolder,
            String subjectLabel,
            String difficulty,
            String questionText,
            String correctAnswer,
            int pointsAwarded) {
    }

    private CampaignProgress() {
    }

    public static int getPoints(int userId) throws SQLException {
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement(
                        "SELECT points FROM users WHERE id = ?")) {
            select.setInt(1, userId);
            try (ResultSet rows = select.executeQuery()) {
                if (!rows.next()) {
                    return 0;
                }
                return rows.getInt("points");
            }
        }
    }

    public static List<String> answeredKeys(int userId) throws SQLException {
        List<String> keys = new ArrayList<>();
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement(
                        "SELECT question_key FROM campaign_correct WHERE user_id = ?")) {
            select.setInt(1, userId);
            try (ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    keys.add(rows.getString("question_key"));
                }
            }
        }
        return keys;
    }

    /** Records a correct answer if new. Returns points awarded (0 if already recorded). */
    public static int recordCorrect(int userId, Question question) throws SQLException {
        try (Connection connection = Database.connect()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement insert = connection.prepareStatement("""
                        INSERT INTO campaign_correct
                        (user_id, question_key, subject, difficulty, question_text, correct_answer, points_awarded)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        ON CONFLICT (user_id, question_key) DO NOTHING
                        """)) {
                    insert.setInt(1, userId);
                    insert.setString(2, question.getKey());
                    insert.setString(3, question.getSubject().getFolderName());
                    insert.setString(4, question.getDifficulty().getFolderName());
                    insert.setString(5, question.getQuestion());
                    insert.setString(6, question.getCorrectChoice());
                    insert.setInt(7, question.getPoints());
                    int added = insert.executeUpdate();
                    if (added == 0) {
                        connection.rollback();
                        return 0;
                    }
                }
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE users SET points = points + ? WHERE id = ?")) {
                    update.setInt(1, question.getPoints());
                    update.setInt(2, userId);
                    update.executeUpdate();
                }
                connection.commit();
                PlayerSession.addPoints(question.getPoints());
                return question.getPoints();
            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public static Map<String, List<CorrectAnswer>> historyBySubject(int userId) throws SQLException {
        Map<String, String> answerLookup = loadAnswerLookup();
        Map<String, List<CorrectAnswer>> grouped = new LinkedHashMap<>();
        for (QuestionBank.Subject subject : QuestionBank.Subject.concrete()) {
            grouped.put(subject.getLabel(), new ArrayList<>());
        }
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement("""
                        SELECT question_key, subject, difficulty, question_text, correct_answer, points_awarded
                        FROM campaign_correct
                        WHERE user_id = ?
                        ORDER BY subject, answered_at
                        """)) {
            select.setInt(1, userId);
            try (ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    String folder = rows.getString("subject");
                    String label;
                    try {
                        label = QuestionBank.Subject.fromFolder(folder).getLabel();
                    } catch (IllegalArgumentException ex) {
                        label = folder;
                        grouped.putIfAbsent(label, new ArrayList<>());
                    }
                    String storedAnswer = rows.getString("correct_answer");
                    if (storedAnswer == null || storedAnswer.isBlank()) {
                        storedAnswer = answerLookup.getOrDefault(rows.getString("question_key"), "(unknown)");
                    }
                    grouped.get(label).add(new CorrectAnswer(
                            folder,
                            label,
                            rows.getString("difficulty"),
                            rows.getString("question_text"),
                            storedAnswer,
                            rows.getInt("points_awarded")));
                }
            }
        }
        return grouped;
    }

    private static Map<String, String> loadAnswerLookup() {
        Map<String, String> lookup = new HashMap<>();
        try {
            for (QuestionBank.Subject subject : QuestionBank.Subject.concrete()) {
                for (Question question : QuestionBank.loadAll(subject)) {
                    lookup.put(question.getKey(), question.getCorrectChoice());
                }
            }
        } catch (IOException ignored) {
            // History still works with stored answers when files are missing.
        }
        return lookup;
    }
}

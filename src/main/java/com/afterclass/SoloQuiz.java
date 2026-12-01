package com.afterclass;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class SoloQuiz {

    private final int id;
    private final String name;
    private final List<SoloQuestion> questions;

    public SoloQuiz(int id, String name, List<SoloQuestion> questions) {
        this.id = id;
        this.name = name;
        this.questions = List.copyOf(questions);
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<SoloQuestion> getQuestions() {
        return questions;
    }

    @Override
    public String toString() {
        return name + " (" + questions.size() + " questions)";
    }

    public static String save(int userId, String name, List<SoloQuestion> questions) {
        return save(userId, 0, name, questions);
    }

    /** Saves a new quiz, or updates an existing one when quizId > 0. */
    public static String save(int userId, int quizId, String name, List<SoloQuestion> questions) {
        String label = name == null ? "" : name.trim();
        if (label.isEmpty()) {
            return "Enter a name for this quiz.";
        }
        if (label.length() > 80) {
            return "Use a name with 80 characters or fewer.";
        }
        if (questions == null || questions.isEmpty()) {
            return "Add at least one question before saving.";
        }
        String json = new Gson().toJson(toData(questions));
        try (Connection connection = Database.connect()) {
            if (quizId > 0) {
                try (PreparedStatement update = connection.prepareStatement("""
                        UPDATE solo_quizzes
                        SET name = ?, questions_json = ?
                        WHERE id = ? AND user_id = ?
                        """)) {
                    update.setString(1, label);
                    update.setString(2, json);
                    update.setInt(3, quizId);
                    update.setInt(4, userId);
                    if (update.executeUpdate() == 0) {
                        return "That quiz was not found.";
                    }
                    return "Updated quiz \"" + label + "\".";
                }
            }
            try (PreparedStatement update = connection.prepareStatement("""
                    UPDATE solo_quizzes SET questions_json = ? WHERE user_id = ? AND name = ?
                    """)) {
                update.setString(1, json);
                update.setInt(2, userId);
                update.setString(3, label);
                if (update.executeUpdate() > 0) {
                    return "Updated quiz \"" + label + "\".";
                }
            }
            try (PreparedStatement insert = connection.prepareStatement("""
                    INSERT INTO solo_quizzes (user_id, name, questions_json)
                    VALUES (?, ?, ?)
                    """)) {
                insert.setInt(1, userId);
                insert.setString(2, label);
                insert.setString(3, json);
                insert.executeUpdate();
            }
        } catch (SQLException ex) {
            return Database.explain(ex);
        }
        return "Saved quiz \"" + label + "\".";
    }

    public static List<SoloQuiz> listFor(int userId) throws SQLException {
        List<SoloQuiz> quizzes = new ArrayList<>();
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement("""
                        SELECT id, name, questions_json
                        FROM solo_quizzes
                        WHERE user_id = ?
                        ORDER BY name
                        """)) {
            select.setInt(1, userId);
            try (ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    try {
                        quizzes.add(new SoloQuiz(
                                rows.getInt("id"),
                                rows.getString("name"),
                                fromJson(rows.getString("questions_json"))));
                    } catch (RuntimeException ignored) {
                        // Skip a corrupt quiz row instead of crashing the whole list screen.
                    }
                }
            }
        }
        return quizzes;
    }

    public static SoloQuiz find(int userId, int quizId) {
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement("""
                        SELECT id, name, questions_json
                        FROM solo_quizzes
                        WHERE user_id = ? AND id = ?
                        """)) {
            select.setInt(1, userId);
            select.setInt(2, quizId);
            try (ResultSet rows = select.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }
                return new SoloQuiz(
                        rows.getInt("id"),
                        rows.getString("name"),
                        fromJson(rows.getString("questions_json")));
            }
        } catch (SQLException ex) {
            return null;
        }
    }

    public static String delete(int userId, int quizId) {
        try (Connection connection = Database.connect();
                PreparedStatement delete = connection.prepareStatement(
                        "DELETE FROM solo_quizzes WHERE id = ? AND user_id = ?")) {
            delete.setInt(1, quizId);
            delete.setInt(2, userId);
            if (delete.executeUpdate() == 0) {
                return "That quiz was not found.";
            }
        } catch (SQLException ex) {
            return Database.explain(ex);
        }
        return "Quiz deleted.";
    }

    private static List<QuestionData> toData(List<SoloQuestion> questions) {
        List<QuestionData> rows = new ArrayList<>();
        for (SoloQuestion question : questions) {
            QuestionData row = new QuestionData();
            row.question = question.getQuestion();
            row.questionImage = question.getQuestionImage();
            row.choices = question.getChoices();
            row.choiceImages = question.getChoiceImages();
            row.answer = question.getAnswer();
            rows.add(row);
        }
        return rows;
    }

    private static List<SoloQuestion> fromJson(String json) {
        Type type = new TypeToken<List<QuestionData>>() {
        }.getType();
        List<QuestionData> rows = new Gson().fromJson(json, type);
        List<SoloQuestion> questions = new ArrayList<>();
        if (rows == null) {
            return questions;
        }
        for (QuestionData row : rows) {
            if (row.choices == null || row.choices.size() != 4) {
                continue;
            }
            if (row.answer < 0 || row.answer > 3) {
                continue;
            }
            String prompt = row.question == null ? "" : row.question.trim();
            String questionImage = row.questionImage == null ? "" : row.questionImage;
            List<String> choiceImages = new ArrayList<>();
            List<String> choices = new ArrayList<>();
            boolean choicesOk = true;
            for (int i = 0; i < 4; i++) {
                String text = row.choices.get(i) == null ? "" : row.choices.get(i).trim();
                String image = "";
                if (row.choiceImages != null && i < row.choiceImages.size() && row.choiceImages.get(i) != null) {
                    image = row.choiceImages.get(i);
                }
                choices.add(text);
                choiceImages.add(image);
                if (text.isEmpty() && !SoloMedia.hasImage(image)) {
                    choicesOk = false;
                }
            }
            boolean questionOk = !prompt.isEmpty() || SoloMedia.hasImage(questionImage);
            if (!questionOk || !choicesOk) {
                continue;
            }
            questions.add(new SoloQuestion(prompt, questionImage, choices, choiceImages, row.answer));
        }
        return questions;
    }

    private static final class QuestionData {
        String question;
        String questionImage;
        List<String> choices;
        List<String> choiceImages;
        int answer;
    }
}

package com.afterclass;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public final class QuestionBank {

    public enum Subject {
        MATHEMATICS("mathematics", "Mathematics"),
        SCIENCE("science", "Science"),
        ENGLISH("english", "English"),
        HISTORY("history", "History"),
        VALUES("values", "Values"),
        RANDOM("random", "Random");

        private final String folderName;
        private final String label;

        Subject(String folderName, String label) {
            this.folderName = folderName;
            this.label = label;
        }

        public String getFolderName() {
            return folderName;
        }

        public String getLabel() {
            return label;
        }

        public boolean isRandom() {
            return this == RANDOM;
        }

        public static Subject[] playable() {
            return values();
        }

        public static Subject[] concrete() {
            return new Subject[]{MATHEMATICS, SCIENCE, ENGLISH, HISTORY, VALUES};
        }

        public static Subject fromFolder(String folderName) {
            for (Subject subject : concrete()) {
                if (subject.folderName.equalsIgnoreCase(folderName)) {
                    return subject;
                }
            }
            throw new IllegalArgumentException("Unknown subject folder: " + folderName);
        }
    }

    private QuestionBank() {
    }

    public static Path questionsFolder() {
        return Path.of(System.getProperty("user.dir"), "assets", "questions");
    }

    public static Path fileFor(Subject subject, Difficulty difficulty) {
        return questionsFolder()
                .resolve(subject.getFolderName())
                .resolve(difficulty.getFolderName() + ".json");
    }

    public static List<Question> load(Subject subject, Difficulty difficulty) throws IOException {
        if (subject.isRandom()) {
            throw new IllegalArgumentException("Load concrete subjects only");
        }
        Path file = fileFor(subject, difficulty);
        if (!Files.exists(file)) {
            throw new IOException("Missing question file: " + file);
        }
        try (Reader reader = Files.newBufferedReader(file)) {
            Type type = new TypeToken<List<QuestionData>>() {
            }.getType();
            List<QuestionData> rows = new Gson().fromJson(reader, type);
            if (rows == null || rows.isEmpty()) {
                throw new IOException("No questions found in " + file);
            }
            List<Question> questions = new ArrayList<>();
            for (int i = 0; i < rows.size(); i++) {
                QuestionData row = rows.get(i);
                if (row.question == null || row.question.isBlank()) {
                    throw new IOException("Question " + (i + 1) + " is missing text in " + file);
                }
                if (row.choices == null || row.choices.size() < 2) {
                    throw new IOException("Question " + (i + 1) + " needs at least 2 choices in " + file);
                }
                if (row.answer < 0 || row.answer >= row.choices.size()) {
                    throw new IOException("Question " + (i + 1) + " has an invalid answer index in " + file);
                }
                questions.add(new Question(subject, difficulty, row.question.trim(), row.choices, row.answer));
            }
            return questions;
        }
    }

    public static List<Question> loadAll(Subject subject) throws IOException {
        List<Question> all = new ArrayList<>();
        if (subject.isRandom()) {
            for (Subject concrete : Subject.concrete()) {
                all.addAll(loadAll(concrete));
            }
            return all;
        }
        for (Difficulty difficulty : Difficulty.values()) {
            Path file = fileFor(subject, difficulty);
            if (Files.exists(file)) {
                all.addAll(load(subject, difficulty));
            }
        }
        return all;
    }

    /** Unused campaign questions for this user, shuffled. */
    public static List<Question> loadUnusedShuffled(int userId, Subject subject)
            throws IOException, SQLException {
        Set<String> answered = new HashSet<>(CampaignProgress.answeredKeys(userId));
        List<Question> unused = new ArrayList<>();
        for (Question question : loadAll(subject)) {
            if (!answered.contains(question.getKey())) {
                unused.add(question);
            }
        }
        Collections.shuffle(unused, ThreadLocalRandom.current());
        return unused;
    }

    public static String describeFolder() {
        return questionsFolder().toAbsolutePath().toString();
    }

    private static final class QuestionData {
        String question;
        List<String> choices;
        int answer;
    }
}

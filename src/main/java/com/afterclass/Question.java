package com.afterclass;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

public final class Question {

    private final String key;
    private final QuestionBank.Subject subject;
    private final Difficulty difficulty;
    private final String question;
    private final List<String> choices;
    private final int answer;

    public Question(
            QuestionBank.Subject subject,
            Difficulty difficulty,
            String question,
            List<String> choices,
            int answer) {
        this.subject = subject;
        this.difficulty = difficulty;
        this.question = question;
        this.choices = List.copyOf(choices);
        this.answer = answer;
        this.key = buildKey(subject, difficulty, question);
    }

    public String getKey() {
        return key;
    }

    public QuestionBank.Subject getSubject() {
        return subject;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public String getQuestion() {
        return question;
    }

    public List<String> getChoices() {
        return choices;
    }

    public int getAnswer() {
        return answer;
    }

    public int getPoints() {
        return switch (difficulty) {
            case EASY -> 1;
            case MODERATE -> 2;
            case DIFFICULT -> 3;
        };
    }

    public boolean isCorrect(int choiceIndex) {
        return choiceIndex == answer;
    }

    public String getCorrectChoice() {
        return choices.get(answer);
    }

    private static String buildKey(QuestionBank.Subject subject, Difficulty difficulty, String question) {
        String raw = subject.getFolderName() + "|" + difficulty.getFolderName() + "|" + question.trim();
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            return Integer.toHexString(raw.hashCode());
        }
    }
}

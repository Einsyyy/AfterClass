package com.afterclass;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Lesson and exam progress. Rewards are inserted once, in the same transaction as the balance update. */
public final class AcademicProgress {

    public record Attempt(String lessonId, int bestScore, int attempts, boolean passed) {
    }

    public record Outcome(
            String activityId,
            int score,
            int total,
            int stars,
            boolean passed,
            boolean perfect,
            int xpEarned,
            int coinsEarned,
            int bestScore,
            List<String> unlocked) {
    }

    private AcademicProgress() {
    }

    public static int xp(int userId) throws SQLException {
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement(
                        "SELECT xp FROM users WHERE id = ?")) {
            select.setInt(1, userId);
            try (ResultSet rows = select.executeQuery()) {
                if (!rows.next()) {
                    return 0;
                }
                return rows.getInt("xp");
            }
        }
    }

    public static Map<String, Attempt> attempts(int userId) throws SQLException {
        Map<String, Attempt> found = new HashMap<>();
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement("""
                        SELECT lesson_id, best_score, attempts, passed
                        FROM academic_attempts
                        WHERE user_id = ?
                        """)) {
            select.setInt(1, userId);
            try (ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    Attempt attempt = new Attempt(
                            rows.getString("lesson_id"),
                            rows.getInt("best_score"),
                            rows.getInt("attempts"),
                            rows.getBoolean("passed"));
                    found.put(attempt.lessonId(), attempt);
                }
            }
        }
        return found;
    }

    public static boolean lessonUnlocked(Map<String, Attempt> attempts, AcademicCatalog.Lesson lesson) {
        AcademicCatalog.Lesson prior = AcademicCatalog.previous(lesson);
        if (prior == null) {
            return true;
        }
        Attempt earlier = attempts.get(prior.id());
        return earlier != null && earlier.passed();
    }

    public static boolean examUnlocked(Map<String, Attempt> attempts) {
        for (AcademicCatalog.Lesson lesson : AcademicCatalog.lessons()) {
            Attempt attempt = attempts.get(lesson.id());
            if (attempt == null || !attempt.passed()) {
                return false;
            }
        }
        return true;
    }

    /** First unlocked lesson that is not passed, otherwise the exam when it is unlocked and not passed. */
    public static String nextActivityId(Map<String, Attempt> attempts) {
        for (AcademicCatalog.Lesson lesson : AcademicCatalog.lessons()) {
            if (!lessonUnlocked(attempts, lesson)) {
                continue;
            }
            Attempt attempt = attempts.get(lesson.id());
            if (attempt == null || !attempt.passed()) {
                return lesson.id();
            }
        }
        if (examUnlocked(attempts)) {
            Attempt exam = attempts.get(AcademicCatalog.EXAM_ID);
            if (exam == null || !exam.passed()) {
                return AcademicCatalog.EXAM_ID;
            }
        }
        return null;
    }

    public static int passedLessonCount(Map<String, Attempt> attempts) {
        int passed = 0;
        for (AcademicCatalog.Lesson lesson : AcademicCatalog.lessons()) {
            Attempt attempt = attempts.get(lesson.id());
            if (attempt != null && attempt.passed()) {
                passed++;
            }
        }
        return passed;
    }

    public static Outcome recordLesson(int userId, String lessonId, int score) throws SQLException {
        AcademicCatalog.Lesson lesson = AcademicCatalog.lesson(lessonId);
        if (lesson == null) {
            throw new SQLException("Unknown lesson: " + lessonId);
        }
        if (score < 0 || score > AcademicCatalog.LESSON_SIZE) {
            throw new SQLException("Lesson score must be from 0 to " + AcademicCatalog.LESSON_SIZE);
        }
        boolean passed = AcademicCatalog.lessonPassed(score);
        boolean perfect = AcademicCatalog.lessonPerfect(score);
        return record(userId, lessonId, score, AcademicCatalog.LESSON_SIZE, passed, perfect, false, lesson);
    }

    public static Outcome recordExam(int userId, int score) throws SQLException {
        if (score < 0 || score > AcademicCatalog.EXAM_SIZE) {
            throw new SQLException("Exam score must be from 0 to " + AcademicCatalog.EXAM_SIZE);
        }
        boolean passed = AcademicCatalog.examPassed(score);
        boolean perfect = AcademicCatalog.examPerfect(score);
        return record(userId, AcademicCatalog.EXAM_ID, score, AcademicCatalog.EXAM_SIZE, passed, perfect, true, null);
    }

    private static Outcome record(
            int userId,
            String activityId,
            int score,
            int total,
            boolean passed,
            boolean perfect,
            boolean exam,
            AcademicCatalog.Lesson lesson) throws SQLException {
        try (Connection connection = Database.connect()) {
            connection.setAutoCommit(false);
            try {
                boolean wasPassed = false;
                try (PreparedStatement select = connection.prepareStatement("""
                        SELECT passed FROM academic_attempts
                        WHERE user_id = ? AND lesson_id = ?
                        """)) {
                    select.setInt(1, userId);
                    select.setString(2, activityId);
                    try (ResultSet rows = select.executeQuery()) {
                        if (rows.next()) {
                            wasPassed = rows.getBoolean("passed");
                        }
                    }
                }
                try (PreparedStatement upsert = connection.prepareStatement("""
                        INSERT INTO academic_attempts (user_id, lesson_id, best_score, attempts, passed)
                        VALUES (?, ?, ?, 1, ?)
                        ON CONFLICT (user_id, lesson_id) DO UPDATE SET
                            attempts = academic_attempts.attempts + 1,
                            best_score = GREATEST(academic_attempts.best_score, EXCLUDED.best_score),
                            passed = academic_attempts.passed OR EXCLUDED.passed
                        """)) {
                    upsert.setInt(1, userId);
                    upsert.setString(2, activityId);
                    upsert.setInt(3, score);
                    upsert.setBoolean(4, passed);
                    upsert.executeUpdate();
                }

                int xp = 0;
                int coins = 0;
                if (!exam && passed) {
                    int[] passReward = grant(connection, userId, AcademicCatalog.passRewardKey(activityId),
                            AcademicCatalog.PASS_XP, AcademicCatalog.PASS_COINS);
                    xp += passReward[0];
                    coins += passReward[1];
                }
                if (!exam && perfect) {
                    int[] perfectReward = grant(connection, userId, AcademicCatalog.perfectRewardKey(activityId),
                            AcademicCatalog.PERFECT_XP, AcademicCatalog.PERFECT_COINS);
                    xp += perfectReward[0];
                    coins += perfectReward[1];
                }
                if (exam && passed) {
                    int[] passReward = grant(connection, userId, AcademicCatalog.passRewardKey(activityId),
                            AcademicCatalog.EXAM_PASS_XP, AcademicCatalog.EXAM_PASS_COINS);
                    xp += passReward[0];
                    coins += passReward[1];
                }
                if (exam && perfect) {
                    int[] perfectReward = grant(connection, userId, AcademicCatalog.perfectRewardKey(activityId),
                            AcademicCatalog.EXAM_PERFECT_XP, AcademicCatalog.EXAM_PERFECT_COINS);
                    xp += perfectReward[0];
                    coins += perfectReward[1];
                }
                if (!exam && lesson != null && subjectCleared(connection, userId, lesson.subjectId())) {
                    int[] subjectReward = grant(connection, userId, AcademicCatalog.subjectRewardKey(lesson.subjectId()),
                            AcademicCatalog.SUBJECT_XP, AcademicCatalog.SUBJECT_COINS);
                    xp += subjectReward[0];
                    coins += subjectReward[1];
                }
                if (xp > 0 || coins > 0) {
                    try (PreparedStatement update = connection.prepareStatement(
                            "UPDATE users SET xp = xp + ?, points = points + ? WHERE id = ?")) {
                        update.setInt(1, xp);
                        update.setInt(2, coins);
                        update.setInt(3, userId);
                        update.executeUpdate();
                    }
                }

                int best = score;
                try (PreparedStatement select = connection.prepareStatement("""
                        SELECT best_score FROM academic_attempts
                        WHERE user_id = ? AND lesson_id = ?
                        """)) {
                    select.setInt(1, userId);
                    select.setString(2, activityId);
                    try (ResultSet rows = select.executeQuery()) {
                        if (rows.next()) {
                            best = rows.getInt("best_score");
                        }
                    }
                }

                List<String> unlocked = new ArrayList<>();
                if (!wasPassed && passed && !exam && lesson != null) {
                    AcademicCatalog.Lesson following = AcademicCatalog.next(lesson);
                    if (following != null) {
                        unlocked.add(following.title());
                    }
                    if (subjectCleared(connection, userId, lesson.subjectId())) {
                        AcademicCatalog.SubjectTrack track = AcademicCatalog.subject(lesson.subjectId());
                        if (track != null) {
                            unlocked.add(track.label() + " complete");
                        }
                    }
                    if (allLessonsPassed(connection, userId)) {
                        unlocked.add("Academic Challenge");
                    }
                }
                if (!wasPassed && passed && exam) {
                    unlocked.add("Academic Adventure");
                }

                connection.commit();
                if (coins > 0 && User.current() != null && User.current().getId() == userId) {
                    PlayerSession.addPoints(coins);
                }
                int stars = exam ? AcademicCatalog.examStars(score) : AcademicCatalog.stars(score);
                return new Outcome(activityId, score, total, stars, passed, perfect, xp, coins, best, List.copyOf(unlocked));
            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    private static boolean subjectCleared(Connection connection, int userId, String subjectId) throws SQLException {
        AcademicCatalog.SubjectTrack track = AcademicCatalog.subject(subjectId);
        if (track == null) {
            return false;
        }
        for (AcademicCatalog.Lesson lesson : track.lessons()) {
            if (!isPassed(connection, userId, lesson.id())) {
                return false;
            }
        }
        return true;
    }

    private static boolean allLessonsPassed(Connection connection, int userId) throws SQLException {
        for (AcademicCatalog.Lesson lesson : AcademicCatalog.lessons()) {
            if (!isPassed(connection, userId, lesson.id())) {
                return false;
            }
        }
        return true;
    }

    private static boolean isPassed(Connection connection, int userId, String lessonId) throws SQLException {
        try (PreparedStatement select = connection.prepareStatement("""
                SELECT passed FROM academic_attempts
                WHERE user_id = ? AND lesson_id = ?
                """)) {
            select.setInt(1, userId);
            select.setString(2, lessonId);
            try (ResultSet rows = select.executeQuery()) {
                return rows.next() && rows.getBoolean("passed");
            }
        }
    }

    /** Returns the granted xp and coins, or zeros when this reward was already stored. */
    private static int[] grant(Connection connection, int userId, String key, int xp, int coins) throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement("""
                INSERT INTO academic_rewards (user_id, reward_key, xp, coins)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (user_id, reward_key) DO NOTHING
                RETURNING xp, coins
                """)) {
            insert.setInt(1, userId);
            insert.setString(2, key);
            insert.setInt(3, xp);
            insert.setInt(4, coins);
            try (ResultSet rows = insert.executeQuery()) {
                if (!rows.next()) {
                    return new int[] {0, 0};
                }
                return new int[] {rows.getInt("xp"), rows.getInt("coins")};
            }
        }
    }
}

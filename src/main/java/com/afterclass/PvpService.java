package com.afterclass;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public final class PvpService {

    public static final String STATUS_LOBBY = "lobby";
    public static final String STATUS_PLAYING = "playing";
    public static final String STATUS_FINISHED = "finished";

    private static final Gson GSON = new Gson();
    private static final Type QUESTION_LIST = new TypeToken<List<PvpQuestion>>() {
    }.getType();
    private static final char[] CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();

    public record Lobby(
            int id,
            String code,
            int hostUserId,
            String quizName,
            String status,
            int maxPlayers,
            int questionTimerSeconds,
            List<PvpQuestion> questions,
            int currentQuestionIndex,
            Timestamp questionStartedAt) {
    }

    public record Player(int userId, String username, int totalPoints) {
    }

    public record AnswerRow(int userId, int choiceIndex, boolean correct, int pointsAwarded, Timestamp answeredAt) {
    }

    /** Host spectator view of one contestant's status for the current question. */
    public record SpectatorAnswer(
            String username,
            boolean answered,
            int choiceIndex,
            String choiceText,
            boolean correct,
            int pointsAwarded) {
    }

    public record ReadyMember(String username, boolean ready) {
    }

    public record ReadyStatus(int readyCount, int totalCount, List<ReadyMember> members, boolean allReady) {
    }

    private PvpService() {
    }

    public static String createLobby(
            int hostUserId,
            String hostUsername,
            String quizName,
            int maxPlayers,
            int timerSeconds,
            List<PvpQuestion> questions) {
        if (questions == null || questions.isEmpty()) {
            return "Add at least one question.";
        }
        if (maxPlayers < 2 || maxPlayers > 8) {
            return "Max players must be between 2 and 8.";
        }
        if (timerSeconds < 5 || timerSeconds > 180) {
            return "Timer must be between 5 and 180 seconds.";
        }
        String name = quizName == null || quizName.isBlank() ? "PVP Quiz" : quizName.trim();
        try (Connection connection = Database.connect()) {
            connection.setAutoCommit(false);
            try {
                String code = uniqueCode(connection);
                int lobbyId;
                try (PreparedStatement insert = connection.prepareStatement("""
                        INSERT INTO pvp_lobbies
                            (code, host_user_id, quiz_name, max_players, question_timer_seconds, questions_json, status)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        """, Statement.RETURN_GENERATED_KEYS)) {
                    insert.setString(1, code);
                    insert.setInt(2, hostUserId);
                    insert.setString(3, name);
                    insert.setInt(4, maxPlayers);
                    insert.setInt(5, timerSeconds);
                    insert.setString(6, GSON.toJson(questions));
                    insert.setString(7, STATUS_LOBBY);
                    insert.executeUpdate();
                    try (ResultSet keys = insert.getGeneratedKeys()) {
                        keys.next();
                        lobbyId = keys.getInt(1);
                    }
                }
                try (PreparedStatement insert = connection.prepareStatement("""
                        INSERT INTO pvp_players (lobby_id, user_id, username, total_points)
                        VALUES (?, ?, ?, 0)
                        """)) {
                    insert.setInt(1, lobbyId);
                    insert.setInt(2, hostUserId);
                    insert.setString(3, hostUsername);
                    insert.executeUpdate();
                }
                connection.commit();
                return "OK:" + code;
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

    public static String joinLobby(String code, int userId, String username) {
        String trimmed = code == null ? "" : code.trim().toUpperCase();
        if (!trimmed.matches("[A-Z0-9]{6}")) {
            return "Enter the 6-character lobby code.";
        }
        try (Connection connection = Database.connect()) {
            connection.setAutoCommit(false);
            try {
                Lobby lobby;
                try (PreparedStatement select = connection.prepareStatement("""
                        SELECT id, code, host_user_id, quiz_name, status, max_players, question_timer_seconds,
                               questions_json, current_question_index, question_started_at
                        FROM pvp_lobbies WHERE code = ? FOR UPDATE
                        """)) {
                    select.setString(1, trimmed);
                    try (ResultSet rows = select.executeQuery()) {
                        if (!rows.next()) {
                            connection.rollback();
                            return "No lobby uses that code.";
                        }
                        lobby = readLobby(rows);
                    }
                }
                if (!STATUS_LOBBY.equals(lobby.status())) {
                    connection.rollback();
                    return "That lobby already started or finished.";
                }
                int count = playerCount(connection, lobby.id());
                boolean alreadyIn = isPlayer(connection, lobby.id(), userId);
                if (!alreadyIn && count >= lobby.maxPlayers()) {
                    connection.rollback();
                    return "That lobby is full.";
                }
                if (!alreadyIn) {
                    try (PreparedStatement insert = connection.prepareStatement("""
                            INSERT INTO pvp_players (lobby_id, user_id, username, total_points)
                            VALUES (?, ?, ?, 0)
                            """)) {
                        insert.setInt(1, lobby.id());
                        insert.setInt(2, userId);
                        insert.setString(3, username);
                        insert.executeUpdate();
                    }
                }
                connection.commit();
                return "OK:" + lobby.id();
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

    public static Lobby findByCode(String code) throws SQLException {
        String trimmed = code == null ? "" : code.trim().toUpperCase();
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement("""
                        SELECT id, code, host_user_id, quiz_name, status, max_players, question_timer_seconds,
                               questions_json, current_question_index, question_started_at
                        FROM pvp_lobbies WHERE code = ?
                        """)) {
            select.setString(1, trimmed);
            try (ResultSet rows = select.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }
                return readLobby(rows);
            }
        }
    }

    public static Lobby findById(int lobbyId) throws SQLException {
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement("""
                        SELECT id, code, host_user_id, quiz_name, status, max_players, question_timer_seconds,
                               questions_json, current_question_index, question_started_at
                        FROM pvp_lobbies WHERE id = ?
                        """)) {
            select.setInt(1, lobbyId);
            try (ResultSet rows = select.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }
                return readLobby(rows);
            }
        }
    }

    public static List<Player> players(int lobbyId) throws SQLException {
        List<Player> list = new ArrayList<>();
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement("""
                        SELECT user_id, username, total_points
                        FROM pvp_players
                        WHERE lobby_id = ?
                        ORDER BY total_points DESC, username ASC
                        """)) {
            select.setInt(1, lobbyId);
            try (ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    list.add(new Player(
                            rows.getInt("user_id"),
                            rows.getString("username"),
                            rows.getInt("total_points")));
                }
            }
        }
        return list;
    }

    public static String startMatch(int lobbyId, int hostUserId) {
        try (Connection connection = Database.connect()) {
            connection.setAutoCommit(false);
            try {
                Lobby lobby;
                try (PreparedStatement select = connection.prepareStatement("""
                        SELECT id, code, host_user_id, quiz_name, status, max_players, question_timer_seconds,
                               questions_json, current_question_index, question_started_at
                        FROM pvp_lobbies WHERE id = ? FOR UPDATE
                        """)) {
                    select.setInt(1, lobbyId);
                    try (ResultSet rows = select.executeQuery()) {
                        if (!rows.next()) {
                            connection.rollback();
                            return "Lobby not found.";
                        }
                        lobby = readLobby(rows);
                    }
                }
                if (lobby.hostUserId() != hostUserId) {
                    connection.rollback();
                    return "Only the host can start the quiz.";
                }
                if (!STATUS_LOBBY.equals(lobby.status())) {
                    connection.rollback();
                    return "Lobby already started.";
                }
                if (contestantCount(connection, lobbyId, lobby.hostUserId()) < 1) {
                    connection.rollback();
                    return "Need at least 1 other player to start. (Host spectates only.)";
                }
                try (PreparedStatement update = connection.prepareStatement("""
                        UPDATE pvp_lobbies
                        SET status = ?, current_question_index = 0, question_started_at = NULL
                        WHERE id = ?
                        """)) {
                    update.setString(1, STATUS_PLAYING);
                    update.setInt(2, lobbyId);
                    update.executeUpdate();
                }
                clearReady(connection, lobbyId);
                connection.commit();
                return "OK";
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

    public static String submitAnswer(int lobbyId, int userId, int questionIndex, int choiceIndex) {
        try (Connection connection = Database.connect()) {
            connection.setAutoCommit(false);
            try {
                Lobby lobby;
                try (PreparedStatement select = connection.prepareStatement("""
                        SELECT id, code, host_user_id, quiz_name, status, max_players, question_timer_seconds,
                               questions_json, current_question_index, question_started_at
                        FROM pvp_lobbies WHERE id = ? FOR UPDATE
                        """)) {
                    select.setInt(1, lobbyId);
                    try (ResultSet rows = select.executeQuery()) {
                        if (!rows.next()) {
                            connection.rollback();
                            return "Lobby not found.";
                        }
                        lobby = readLobby(rows);
                    }
                }
                if (!STATUS_PLAYING.equals(lobby.status())) {
                    connection.rollback();
                    return "Match is not in progress.";
                }
                if (lobby.questionStartedAt() == null) {
                    connection.rollback();
                    return "Wait for all players to finish loading.";
                }
                if (lobby.currentQuestionIndex() != questionIndex) {
                    connection.rollback();
                    return "That question is no longer active.";
                }
                if (lobby.hostUserId() == userId) {
                    connection.rollback();
                    return "Host spectates only and cannot answer.";
                }
                if (!isPlayer(connection, lobbyId, userId)) {
                    connection.rollback();
                    return "You are not in this lobby.";
                }
                if (hasAnswered(connection, lobbyId, questionIndex, userId)) {
                    connection.rollback();
                    return "You already answered.";
                }
                if (questionIndex < 0 || questionIndex >= lobby.questions().size()) {
                    connection.rollback();
                    return "Invalid question.";
                }
                PvpQuestion question = lobby.questions().get(questionIndex);
                boolean correct = question.isCorrect(choiceIndex);
                int points = 0;
                if (correct) {
                    int rank = countCorrectAnswers(connection, lobbyId, questionIndex) + 1;
                    points = pointsForRank(rank);
                }
                try (PreparedStatement insert = connection.prepareStatement("""
                        INSERT INTO pvp_answers
                            (lobby_id, question_index, user_id, choice_index, correct, points_awarded)
                        VALUES (?, ?, ?, ?, ?, ?)
                        """)) {
                    insert.setInt(1, lobbyId);
                    insert.setInt(2, questionIndex);
                    insert.setInt(3, userId);
                    insert.setInt(4, choiceIndex);
                    insert.setBoolean(5, correct);
                    insert.setInt(6, points);
                    insert.executeUpdate();
                }
                if (points > 0) {
                    try (PreparedStatement update = connection.prepareStatement("""
                            UPDATE pvp_players SET total_points = total_points + ? WHERE lobby_id = ? AND user_id = ?
                            """)) {
                        update.setInt(1, points);
                        update.setInt(2, lobbyId);
                        update.setInt(3, userId);
                        update.executeUpdate();
                    }
                }
                connection.commit();
                tryAdvance(lobbyId);
                return correct ? ("Correct! +" + points + " pts") : "Wrong answer.";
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

    /** Advances when everyone answered or the timer expired. Safe to call from any client. */
    public static void tryAdvance(int lobbyId) {
        try (Connection connection = Database.connect()) {
            connection.setAutoCommit(false);
            try {
                Lobby lobby;
                try (PreparedStatement select = connection.prepareStatement("""
                        SELECT id, code, host_user_id, quiz_name, status, max_players, question_timer_seconds,
                               questions_json, current_question_index, question_started_at
                        FROM pvp_lobbies WHERE id = ? FOR UPDATE
                        """)) {
                    select.setInt(1, lobbyId);
                    try (ResultSet rows = select.executeQuery()) {
                        if (!rows.next()) {
                            connection.rollback();
                            return;
                        }
                        lobby = readLobby(rows);
                    }
                }
                if (!STATUS_PLAYING.equals(lobby.status())) {
                    connection.rollback();
                    return;
                }
                int contestants = contestantCount(connection, lobby.id(), lobby.hostUserId());
                int answers = answerCount(connection, lobby.id(), lobby.currentQuestionIndex());
                boolean allAnswered = contestants > 0 && answers >= contestants;
                boolean timedOut = false;
                if (lobby.questionStartedAt() != null) {
                    long startAt = lobby.questionStartedAt().getTime();
                    long now = System.currentTimeMillis();
                    // Grace window: timer has not started yet.
                    if (now >= startAt) {
                        timedOut = now >= startAt + lobby.questionTimerSeconds() * 1000L;
                    }
                }
                if (!allAnswered && !timedOut) {
                    connection.rollback();
                    return;
                }
                int next = lobby.currentQuestionIndex() + 1;
                if (next >= lobby.questions().size()) {
                    int updated;
                    try (PreparedStatement update = connection.prepareStatement("""
                            UPDATE pvp_lobbies
                            SET status = ?, question_started_at = NULL
                            WHERE id = ? AND status = ?
                            """)) {
                        update.setString(1, STATUS_FINISHED);
                        update.setInt(2, lobbyId);
                        update.setString(3, STATUS_PLAYING);
                        updated = update.executeUpdate();
                    }
                    connection.commit();
                    if (updated == 1) {
                        recordHistory(lobbyId, lobby.quizName());
                    }
                    return;
                }
                try (PreparedStatement update = connection.prepareStatement("""
                        UPDATE pvp_lobbies
                        SET current_question_index = ?, question_started_at = NULL
                        WHERE id = ?
                        """)) {
                    update.setInt(1, next);
                    update.setInt(2, lobbyId);
                    update.executeUpdate();
                }
                clearReady(connection, lobbyId);
                connection.commit();
            } catch (SQLException ex) {
                connection.rollback();
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException ignored) {
            // Polling clients will retry.
        }
    }

    /** Call when this client's play screen has loaded the current question. */
    public static void markReady(int lobbyId, int userId, int questionIndex) {
        try (Connection connection = Database.connect();
                PreparedStatement insert = connection.prepareStatement("""
                        INSERT INTO pvp_ready (lobby_id, user_id, question_index)
                        VALUES (?, ?, ?)
                        ON CONFLICT (lobby_id, user_id, question_index) DO NOTHING
                        """)) {
            insert.setInt(1, lobbyId);
            insert.setInt(2, userId);
            insert.setInt(3, questionIndex);
            insert.executeUpdate();
        } catch (SQLException ignored) {
            // Will retry on next poll.
        }
        tryBeginQuestion(lobbyId);
    }

    public static ReadyStatus readyStatus(int lobbyId, int questionIndex) throws SQLException {
        Lobby lobby = findById(lobbyId);
        if (lobby == null) {
            return new ReadyStatus(0, 0, List.of(), false);
        }
        List<ReadyMember> members = new ArrayList<>();
        int readyCount = 0;
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement("""
                        SELECT p.username,
                               EXISTS (
                                   SELECT 1 FROM pvp_ready r
                                   WHERE r.lobby_id = p.lobby_id
                                     AND r.user_id = p.user_id
                                     AND r.question_index = ?
                               ) AS is_ready
                        FROM pvp_players p
                        WHERE p.lobby_id = ?
                        ORDER BY p.username ASC
                        """)) {
            select.setInt(1, questionIndex);
            select.setInt(2, lobbyId);
            try (ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    boolean ready = rows.getBoolean("is_ready");
                    if (ready) {
                        readyCount++;
                    }
                    members.add(new ReadyMember(rows.getString("username"), ready));
                }
            }
        }
        int total = members.size();
        return new ReadyStatus(readyCount, total, members, total > 0 && readyCount >= total);
    }

    /** Starts the question timer once every lobby member has loaded. */
    public static void tryBeginQuestion(int lobbyId) {
        try (Connection connection = Database.connect()) {
            connection.setAutoCommit(false);
            try {
                Lobby lobby;
                try (PreparedStatement select = connection.prepareStatement("""
                        SELECT id, code, host_user_id, quiz_name, status, max_players, question_timer_seconds,
                               questions_json, current_question_index, question_started_at
                        FROM pvp_lobbies WHERE id = ? FOR UPDATE
                        """)) {
                    select.setInt(1, lobbyId);
                    try (ResultSet rows = select.executeQuery()) {
                        if (!rows.next()) {
                            connection.rollback();
                            return;
                        }
                        lobby = readLobby(rows);
                    }
                }
                if (!STATUS_PLAYING.equals(lobby.status()) || lobby.questionStartedAt() != null) {
                    connection.rollback();
                    return;
                }
                int total;
                int ready;
                try (PreparedStatement select = connection.prepareStatement(
                        "SELECT COUNT(*) FROM pvp_players WHERE lobby_id = ?")) {
                    select.setInt(1, lobbyId);
                    try (ResultSet rows = select.executeQuery()) {
                        rows.next();
                        total = rows.getInt(1);
                    }
                }
                try (PreparedStatement select = connection.prepareStatement("""
                        SELECT COUNT(*) FROM pvp_ready
                        WHERE lobby_id = ? AND question_index = ?
                        """)) {
                    select.setInt(1, lobbyId);
                    select.setInt(2, lobby.currentQuestionIndex());
                    try (ResultSet rows = select.executeQuery()) {
                        rows.next();
                        ready = rows.getInt(1);
                    }
                }
                if (total <= 0 || ready < total) {
                    connection.rollback();
                    return;
                }
                try (PreparedStatement update = connection.prepareStatement("""
                        UPDATE pvp_lobbies
                        SET question_started_at = NOW()
                        WHERE id = ? AND question_started_at IS NULL AND status = ?
                        """)) {
                    update.setInt(1, lobbyId);
                    update.setString(2, STATUS_PLAYING);
                    update.executeUpdate();
                }
                connection.commit();
            } catch (SQLException ex) {
                connection.rollback();
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException ignored) {
            // Polling clients will retry.
        }
    }

    private static void clearReady(Connection connection, int lobbyId) throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement(
                "DELETE FROM pvp_ready WHERE lobby_id = ?")) {
            delete.setInt(1, lobbyId);
            delete.executeUpdate();
        }
    }

    public static boolean hasAnswered(int lobbyId, int questionIndex, int userId) throws SQLException {
        try (Connection connection = Database.connect()) {
            return hasAnswered(connection, lobbyId, questionIndex, userId);
        }
    }

    public static List<Player> contestants(int lobbyId) throws SQLException {
        Lobby lobby = findById(lobbyId);
        if (lobby == null) {
            return List.of();
        }
        List<Player> list = new ArrayList<>();
        for (Player player : players(lobbyId)) {
            if (player.userId() != lobby.hostUserId()) {
                list.add(player);
            }
        }
        return list;
    }

    public static List<Player> topPlayers(int lobbyId, int limit) throws SQLException {
        List<Player> all = contestants(lobbyId);
        if (all.size() <= limit) {
            return all;
        }
        return all.subList(0, limit);
    }

    public static List<SpectatorAnswer> spectatorAnswers(int lobbyId, int questionIndex) throws SQLException {
        Lobby lobby = findById(lobbyId);
        if (lobby == null || questionIndex < 0 || questionIndex >= lobby.questions().size()) {
            return List.of();
        }
        PvpQuestion question = lobby.questions().get(questionIndex);
        List<SpectatorAnswer> rows = new ArrayList<>();
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement("""
                        SELECT p.user_id, p.username, a.choice_index, a.correct, a.points_awarded
                        FROM pvp_players p
                        LEFT JOIN pvp_answers a
                            ON a.lobby_id = p.lobby_id
                           AND a.user_id = p.user_id
                           AND a.question_index = ?
                        WHERE p.lobby_id = ? AND p.user_id <> ?
                        ORDER BY p.username ASC
                        """)) {
            select.setInt(1, questionIndex);
            select.setInt(2, lobbyId);
            select.setInt(3, lobby.hostUserId());
            try (ResultSet result = select.executeQuery()) {
                while (result.next()) {
                    Object choiceObj = result.getObject("choice_index");
                    if (choiceObj == null) {
                        rows.add(new SpectatorAnswer(
                                result.getString("username"),
                                false,
                                -1,
                                "",
                                false,
                                0));
                        continue;
                    }
                    int choiceIndex = result.getInt("choice_index");
                    String choiceText = "";
                    if (choiceIndex >= 0 && choiceIndex < question.choices().size()) {
                        choiceText = question.choices().get(choiceIndex);
                        if (choiceText.isBlank() && PvpMedia.hasImage(question.choiceImage(choiceIndex))) {
                            choiceText = "[image]";
                        }
                    }
                    rows.add(new SpectatorAnswer(
                            result.getString("username"),
                            true,
                            choiceIndex,
                            choiceText,
                            result.getBoolean("correct"),
                            result.getInt("points_awarded")));
                }
            }
        }
        return rows;
    }

    public static String leaveLobby(int lobbyId, int userId) {
        try (Connection connection = Database.connect()) {
            connection.setAutoCommit(false);
            try {
                Lobby lobby;
                try (PreparedStatement select = connection.prepareStatement("""
                        SELECT id, code, host_user_id, quiz_name, status, max_players, question_timer_seconds,
                               questions_json, current_question_index, question_started_at
                        FROM pvp_lobbies WHERE id = ? FOR UPDATE
                        """)) {
                    select.setInt(1, lobbyId);
                    try (ResultSet rows = select.executeQuery()) {
                        if (!rows.next()) {
                            connection.rollback();
                            return "Lobby not found.";
                        }
                        lobby = readLobby(rows);
                    }
                }
                if (STATUS_FINISHED.equals(lobby.status())) {
                    connection.rollback();
                    return "Match already finished.";
                }
                if (lobby.hostUserId() == userId) {
                    try (PreparedStatement delete = connection.prepareStatement(
                            "DELETE FROM pvp_lobbies WHERE id = ?")) {
                        delete.setInt(1, lobbyId);
                        delete.executeUpdate();
                    }
                    connection.commit();
                    return STATUS_PLAYING.equals(lobby.status())
                            ? "You left and closed the match."
                            : "You left and closed the lobby.";
                }
                try (PreparedStatement delete = connection.prepareStatement(
                        "DELETE FROM pvp_players WHERE lobby_id = ? AND user_id = ?")) {
                    delete.setInt(1, lobbyId);
                    delete.setInt(2, userId);
                    delete.executeUpdate();
                }
                connection.commit();
                if (STATUS_PLAYING.equals(lobby.status())) {
                    tryAdvance(lobbyId);
                    return "You left the match.";
                }
                return "You left the lobby.";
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

    private static void recordHistory(int lobbyId, String quizName) {
        try {
            Lobby lobby = findById(lobbyId);
            if (lobby == null) {
                return;
            }
            List<Player> ranked = contestants(lobbyId);
            int count = ranked.size();
            List<PvpHistory.TopEntry> top3 = new ArrayList<>();
            for (int i = 0; i < Math.min(3, ranked.size()); i++) {
                Player player = ranked.get(i);
                top3.add(new PvpHistory.TopEntry(player.username(), player.totalPoints()));
            }

            List<PvpHistory.AnsweredItem> hostQuestions = new ArrayList<>();
            for (PvpQuestion question : lobby.questions()) {
                String qText = question.question().isBlank() ? "[image question]" : question.question();
                hostQuestions.add(new PvpHistory.AnsweredItem(
                        qText,
                        "(host spectated)",
                        question.getCorrectChoice(),
                        false));
            }
            PvpHistory.recordCreated(lobby.hostUserId(), quizName, top3, hostQuestions);

            for (int i = 0; i < ranked.size(); i++) {
                Player player = ranked.get(i);
                List<PvpHistory.AnsweredItem> answers = buildPlayerAnswers(lobby, player.userId());
                PvpHistory.recordPlay(
                        player.userId(),
                        quizName,
                        player.totalPoints(),
                        i + 1,
                        count,
                        answers);
            }
        } catch (SQLException ignored) {
            // Best effort.
        }
    }

    private static List<PvpHistory.AnsweredItem> buildPlayerAnswers(Lobby lobby, int userId) throws SQLException {
        List<PvpHistory.AnsweredItem> items = new ArrayList<>();
        List<PvpQuestion> questions = lobby.questions();
        try (Connection connection = Database.connect();
                PreparedStatement select = connection.prepareStatement("""
                        SELECT question_index, choice_index, correct
                        FROM pvp_answers
                        WHERE lobby_id = ? AND user_id = ?
                        """)) {
            select.setInt(1, lobby.id());
            select.setInt(2, userId);
            java.util.Map<Integer, int[]> byIndex = new java.util.HashMap<>();
            try (ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    byIndex.put(
                            rows.getInt("question_index"),
                            new int[]{rows.getInt("choice_index"), rows.getBoolean("correct") ? 1 : 0});
                }
            }
            for (int i = 0; i < questions.size(); i++) {
                PvpQuestion question = questions.get(i);
                String qText = question.question().isBlank() ? "[image question]" : question.question();
                int[] answer = byIndex.get(i);
                if (answer == null) {
                    items.add(new PvpHistory.AnsweredItem(
                            qText,
                            "(no answer)",
                            question.getCorrectChoice(),
                            false));
                    continue;
                }
                int choiceIndex = answer[0];
                String userAnswer = "";
                if (choiceIndex >= 0 && choiceIndex < question.choices().size()) {
                    userAnswer = question.choices().get(choiceIndex);
                    if (userAnswer.isBlank() && PvpMedia.hasImage(question.choiceImage(choiceIndex))) {
                        userAnswer = "[image]";
                    }
                }
                items.add(new PvpHistory.AnsweredItem(
                        qText,
                        userAnswer.isBlank() ? "(blank)" : userAnswer,
                        question.getCorrectChoice(),
                        answer[1] == 1));
            }
        }
        return items;
    }

    private static int pointsForRank(int rank) {
        if (rank == 1) {
            return 5;
        }
        if (rank == 2) {
            return 4;
        }
        if (rank == 3) {
            return 3;
        }
        return 1;
    }

    private static String uniqueCode(Connection connection) throws SQLException {
        Random random = ThreadLocalRandom.current();
        for (int attempt = 0; attempt < 40; attempt++) {
            char[] chars = new char[6];
            for (int i = 0; i < 6; i++) {
                chars[i] = CODE_CHARS[random.nextInt(CODE_CHARS.length)];
            }
            String code = new String(chars);
            try (PreparedStatement select = connection.prepareStatement(
                    "SELECT 1 FROM pvp_lobbies WHERE code = ?")) {
                select.setString(1, code);
                try (ResultSet rows = select.executeQuery()) {
                    if (!rows.next()) {
                        return code;
                    }
                }
            }
        }
        throw new SQLException("Could not generate a unique lobby code.");
    }

    private static Lobby readLobby(ResultSet rows) throws SQLException {
        List<PvpQuestion> questions = GSON.fromJson(rows.getString("questions_json"), QUESTION_LIST);
        if (questions == null) {
            questions = List.of();
        }
        return new Lobby(
                rows.getInt("id"),
                rows.getString("code"),
                rows.getInt("host_user_id"),
                rows.getString("quiz_name"),
                rows.getString("status"),
                rows.getInt("max_players"),
                rows.getInt("question_timer_seconds"),
                questions,
                rows.getInt("current_question_index"),
                rows.getTimestamp("question_started_at"));
    }

    private static int playerCount(Connection connection, int lobbyId) throws SQLException {
        try (PreparedStatement select = connection.prepareStatement(
                "SELECT COUNT(*) FROM pvp_players WHERE lobby_id = ?")) {
            select.setInt(1, lobbyId);
            try (ResultSet rows = select.executeQuery()) {
                rows.next();
                return rows.getInt(1);
            }
        }
    }

    private static int contestantCount(Connection connection, int lobbyId, int hostUserId) throws SQLException {
        try (PreparedStatement select = connection.prepareStatement(
                "SELECT COUNT(*) FROM pvp_players WHERE lobby_id = ? AND user_id <> ?")) {
            select.setInt(1, lobbyId);
            select.setInt(2, hostUserId);
            try (ResultSet rows = select.executeQuery()) {
                rows.next();
                return rows.getInt(1);
            }
        }
    }

    private static boolean isPlayer(Connection connection, int lobbyId, int userId) throws SQLException {
        try (PreparedStatement select = connection.prepareStatement(
                "SELECT 1 FROM pvp_players WHERE lobby_id = ? AND user_id = ?")) {
            select.setInt(1, lobbyId);
            select.setInt(2, userId);
            try (ResultSet rows = select.executeQuery()) {
                return rows.next();
            }
        }
    }

    private static boolean hasAnswered(Connection connection, int lobbyId, int questionIndex, int userId)
            throws SQLException {
        try (PreparedStatement select = connection.prepareStatement("""
                SELECT 1 FROM pvp_answers
                WHERE lobby_id = ? AND question_index = ? AND user_id = ?
                """)) {
            select.setInt(1, lobbyId);
            select.setInt(2, questionIndex);
            select.setInt(3, userId);
            try (ResultSet rows = select.executeQuery()) {
                return rows.next();
            }
        }
    }

    private static int countCorrectAnswers(Connection connection, int lobbyId, int questionIndex)
            throws SQLException {
        try (PreparedStatement select = connection.prepareStatement("""
                SELECT COUNT(*) FROM pvp_answers
                WHERE lobby_id = ? AND question_index = ? AND correct = TRUE
                """)) {
            select.setInt(1, lobbyId);
            select.setInt(2, questionIndex);
            try (ResultSet rows = select.executeQuery()) {
                rows.next();
                return rows.getInt(1);
            }
        }
    }

    private static int answerCount(Connection connection, int lobbyId, int questionIndex) throws SQLException {
        try (PreparedStatement select = connection.prepareStatement("""
                SELECT COUNT(*) FROM pvp_answers
                WHERE lobby_id = ? AND question_index = ?
                """)) {
            select.setInt(1, lobbyId);
            select.setInt(2, questionIndex);
            try (ResultSet rows = select.executeQuery()) {
                rows.next();
                return rows.getInt(1);
            }
        }
    }
}

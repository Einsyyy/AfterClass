package com.afterclass;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

public final class Database {

    /** Schema is created once per process. Repeating it on every query made login and screens stall. */
    private static volatile boolean schemaReady;
    private static HikariDataSource pool;

    private Database() {
    }

    /** Open the pool during the landing screen so the first login does not pay the SSL handshake. */
    public static void warmUp() {
        Thread worker = new Thread(() -> {
            try (Connection connection = connect()) {
                connection.isValid(2);
            } catch (SQLException ignored) {
                // Login will surface the real error.
            }
        }, "afterclass-db-warmup");
        worker.setDaemon(true);
        worker.start();
    }

    public static Connection connect() throws SQLException {
        HikariDataSource source = pool();
        Connection connection = source.getConnection();
        if (!schemaReady) {
            synchronized (Database.class) {
                if (!schemaReady) {
                    createTables(connection);
                    schemaReady = true;
                }
            }
        }
        return connection;
    }

    private static HikariDataSource pool() throws SQLException {
        HikariDataSource existing = pool;
        if (existing != null) {
            return existing;
        }
        synchronized (Database.class) {
            if (pool != null) {
                return pool;
            }
            Properties config = loadConfig("supabase.properties");
            String url = config.getProperty("supabase.db.url", "").trim();
            String user = config.getProperty("supabase.db.user", "").trim();
            String password = config.getProperty("supabase.db.password", "").trim();
            if (url.isEmpty() || user.isEmpty() || password.isEmpty()
                    || password.equals("YOUR_DATABASE_PASSWORD")) {
                throw new SQLException("Supabase database is not configured");
            }
            if (!url.contains("sslmode=")) {
                url = url + (url.contains("?") ? "&" : "?") + "sslmode=require";
            }
            HikariConfig hikari = new HikariConfig();
            hikari.setJdbcUrl(url);
            hikari.setUsername(user);
            hikari.setPassword(password);
            hikari.setMaximumPoolSize(4);
            hikari.setMinimumIdle(1);
            hikari.setConnectionTimeout(8_000);
            hikari.setIdleTimeout(60_000);
            hikari.setMaxLifetime(10 * 60_000);
            hikari.setPoolName("afterclass");
            pool = new HikariDataSource(hikari);
            return pool;
        }
    }

    public static Properties loadConfig(String fileName) throws SQLException {
        Path path = Path.of(System.getProperty("user.dir"), "config", fileName);
        if (!Files.exists(path)) {
            throw new SQLException("Missing " + path);
        }
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(path)) {
            properties.load(reader);
        } catch (IOException ex) {
            throw new SQLException("Could not read " + path, ex);
        }
        return properties;
    }

    public static String explain(SQLException ex) {
        String message = ex.getMessage() == null ? "" : ex.getMessage();
        if (message.contains("Supabase database is not configured") || message.contains("Missing ")) {
            return "Supabase is not set up yet. Copy config/supabase.properties.example to "
                    + "config/supabase.properties and paste your Project URL, anon key, and database password. "
                    + "See config/SUPABASE_SETUP.txt.";
        }
        if (message.contains("password authentication failed") || message.contains("FATAL:")) {
            return "Supabase refused the login. Check supabase.db.user and supabase.db.password in "
                    + "config/supabase.properties (Connect → Session pooler in the Supabase dashboard).";
        }
        if (message.contains("Connection refused") || message.contains("UnknownHost")
                || message.contains("Network is unreachable") || message.contains("timed out")) {
            return "Could not reach Supabase. Check your internet connection and supabase.db.url.";
        }
        return "Database error: " + message;
    }

    private static void createTables(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS users (
                        id SERIAL PRIMARY KEY,
                        email VARCHAR(255) NOT NULL UNIQUE,
                        username VARCHAR(50) NOT NULL UNIQUE,
                        password_hash VARCHAR(255) NOT NULL,
                        points INTEGER NOT NULL DEFAULT 0,
                        created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS email_verifications (
                        id SERIAL PRIMARY KEY,
                        email VARCHAR(255) NOT NULL,
                        code CHAR(6) NOT NULL,
                        expires_at TIMESTAMPTZ NOT NULL,
                        used BOOLEAN NOT NULL DEFAULT FALSE,
                        created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS outfits (
                        id SERIAL PRIMARY KEY,
                        user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        name VARCHAR(80) NOT NULL,
                        hair VARCHAR(255) NOT NULL DEFAULT '',
                        eyes VARCHAR(255) NOT NULL DEFAULT '',
                        nose VARCHAR(255) NOT NULL DEFAULT '',
                        mouth VARCHAR(255) NOT NULL DEFAULT '',
                        shirt VARCHAR(255) NOT NULL DEFAULT '',
                        pants VARCHAR(255) NOT NULL DEFAULT '',
                        shoes VARCHAR(255) NOT NULL DEFAULT '',
                        hand VARCHAR(255) NOT NULL DEFAULT '',
                        body VARCHAR(255) NOT NULL DEFAULT '',
                        slots_text TEXT NOT NULL,
                        created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                        UNIQUE (user_id, name)
                    )
                    """);
            ensureColumn(connection, "outfits", "hand", "VARCHAR(255) NOT NULL DEFAULT ''");
            ensureColumn(connection, "outfits", "body", "VARCHAR(255) NOT NULL DEFAULT ''");
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS campaign_correct (
                        id SERIAL PRIMARY KEY,
                        user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        question_key CHAR(64) NOT NULL,
                        subject VARCHAR(32) NOT NULL,
                        difficulty VARCHAR(16) NOT NULL,
                        question_text TEXT NOT NULL,
                        correct_answer VARCHAR(512) NOT NULL DEFAULT '',
                        points_awarded INTEGER NOT NULL,
                        answered_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                        UNIQUE (user_id, question_key)
                    )
                    """);
            ensureColumn(connection, "users", "points", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(connection, "users", "xp", "INTEGER NOT NULL DEFAULT 0");
            ensureColumn(connection, "users", "equipped_look", "TEXT NOT NULL DEFAULT ''");
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS academic_attempts (
                        user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        lesson_id VARCHAR(64) NOT NULL,
                        best_score INTEGER NOT NULL DEFAULT 0,
                        attempts INTEGER NOT NULL DEFAULT 0,
                        passed BOOLEAN NOT NULL DEFAULT FALSE,
                        PRIMARY KEY (user_id, lesson_id)
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS academic_rewards (
                        user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        reward_key VARCHAR(80) NOT NULL,
                        xp INTEGER NOT NULL,
                        coins INTEGER NOT NULL,
                        awarded_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                        PRIMARY KEY (user_id, reward_key)
                    )
                    """);
            ensureColumn(connection, "campaign_correct", "correct_answer", "VARCHAR(512) NOT NULL DEFAULT ''");
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS solo_quizzes (
                        id SERIAL PRIMARY KEY,
                        user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        name VARCHAR(80) NOT NULL,
                        questions_json TEXT NOT NULL,
                        created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                        UNIQUE (user_id, name)
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS solo_history (
                        id SERIAL PRIMARY KEY,
                        user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        quiz_name VARCHAR(80) NOT NULL,
                        score INTEGER NOT NULL,
                        total INTEGER NOT NULL,
                        details_json TEXT NOT NULL DEFAULT '[]',
                        played_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS owned_assets (
                        id SERIAL PRIMARY KEY,
                        user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        asset_key VARCHAR(512) NOT NULL,
                        UNIQUE (user_id, asset_key)
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS shop_transactions (
                        id SERIAL PRIMARY KEY,
                        user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        item_key VARCHAR(512) NOT NULL,
                        item_label VARCHAR(255) NOT NULL,
                        item_type VARCHAR(32) NOT NULL,
                        points_spent INTEGER NOT NULL,
                        bought_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS pvp_lobbies (
                        id SERIAL PRIMARY KEY,
                        code CHAR(6) NOT NULL UNIQUE,
                        host_user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        quiz_name VARCHAR(80) NOT NULL DEFAULT 'PVP Quiz',
                        status VARCHAR(20) NOT NULL DEFAULT 'lobby',
                        max_players INTEGER NOT NULL DEFAULT 4,
                        question_timer_seconds INTEGER NOT NULL DEFAULT 30,
                        questions_json TEXT NOT NULL DEFAULT '[]',
                        current_question_index INTEGER NOT NULL DEFAULT 0,
                        question_started_at TIMESTAMPTZ,
                        created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS pvp_players (
                        id SERIAL PRIMARY KEY,
                        lobby_id INTEGER NOT NULL REFERENCES pvp_lobbies(id) ON DELETE CASCADE,
                        user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        username VARCHAR(50) NOT NULL,
                        total_points INTEGER NOT NULL DEFAULT 0,
                        UNIQUE (lobby_id, user_id)
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS pvp_answers (
                        id SERIAL PRIMARY KEY,
                        lobby_id INTEGER NOT NULL REFERENCES pvp_lobbies(id) ON DELETE CASCADE,
                        question_index INTEGER NOT NULL,
                        user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        choice_index INTEGER NOT NULL,
                        correct BOOLEAN NOT NULL,
                        points_awarded INTEGER NOT NULL DEFAULT 0,
                        answered_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                        UNIQUE (lobby_id, question_index, user_id)
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS pvp_ready (
                        lobby_id INTEGER NOT NULL REFERENCES pvp_lobbies(id) ON DELETE CASCADE,
                        user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        question_index INTEGER NOT NULL,
                        ready_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                        PRIMARY KEY (lobby_id, user_id, question_index)
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS pvp_history (
                        id SERIAL PRIMARY KEY,
                        user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        quiz_name VARCHAR(80) NOT NULL,
                        score INTEGER NOT NULL,
                        placement INTEGER NOT NULL,
                        player_count INTEGER NOT NULL,
                        details_json TEXT NOT NULL DEFAULT '[]',
                        played_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
                    )
                    """);
            ensureColumn(connection, "pvp_history", "details_json", "TEXT NOT NULL DEFAULT '[]'");
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS pvp_created_history (
                        id SERIAL PRIMARY KEY,
                        user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        quiz_name VARCHAR(80) NOT NULL,
                        top3_json TEXT NOT NULL DEFAULT '[]',
                        questions_json TEXT NOT NULL DEFAULT '[]',
                        created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
                    )
                    """);
        }
    }

    private static void ensureColumn(Connection connection, String table, String column, String definition)
            throws SQLException {
        try (var check = connection.prepareStatement("""
                SELECT COUNT(*) FROM information_schema.columns
                WHERE table_schema = 'public' AND table_name = ? AND column_name = ?
                """)) {
            check.setString(1, table);
            check.setString(2, column);
            try (var rows = check.executeQuery()) {
                rows.next();
                if (rows.getInt(1) > 0) {
                    return;
                }
            }
        }
        try (Statement statement = connection.createStatement()) {
            statement.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
        }
    }
}

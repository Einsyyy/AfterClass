-- Run this in the Supabase SQL Editor if you prefer creating tables manually.
-- The Java app also creates these tables automatically on first connect.

CREATE TABLE IF NOT EXISTS users (
    id SERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    points INTEGER NOT NULL DEFAULT 0,
    xp INTEGER NOT NULL DEFAULT 0,
    equipped_look TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS email_verifications (
    id SERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL,
    code CHAR(6) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    used BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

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
);

CREATE TABLE IF NOT EXISTS solo_quizzes (
    id SERIAL PRIMARY KEY,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(80) NOT NULL,
    questions_json TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, name)
);

CREATE TABLE IF NOT EXISTS solo_history (
    id SERIAL PRIMARY KEY,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    quiz_name VARCHAR(80) NOT NULL,
    score INTEGER NOT NULL,
    total INTEGER NOT NULL,
    details_json TEXT NOT NULL DEFAULT '[]',
    played_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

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
);

CREATE TABLE IF NOT EXISTS academic_attempts (
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    lesson_id VARCHAR(64) NOT NULL,
    best_score INTEGER NOT NULL DEFAULT 0,
    attempts INTEGER NOT NULL DEFAULT 0,
    passed BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (user_id, lesson_id)
);

CREATE TABLE IF NOT EXISTS academic_rewards (
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    reward_key VARCHAR(80) NOT NULL,
    xp INTEGER NOT NULL,
    coins INTEGER NOT NULL,
    awarded_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, reward_key)
);

CREATE TABLE IF NOT EXISTS owned_assets (
    id SERIAL PRIMARY KEY,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    asset_key VARCHAR(512) NOT NULL,
    UNIQUE (user_id, asset_key)
);

CREATE TABLE IF NOT EXISTS shop_transactions (
    id SERIAL PRIMARY KEY,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    item_key VARCHAR(512) NOT NULL,
    item_label VARCHAR(255) NOT NULL,
    item_type VARCHAR(32) NOT NULL,
    points_spent INTEGER NOT NULL,
    bought_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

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
);

CREATE TABLE IF NOT EXISTS pvp_players (
    id SERIAL PRIMARY KEY,
    lobby_id INTEGER NOT NULL REFERENCES pvp_lobbies(id) ON DELETE CASCADE,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    username VARCHAR(50) NOT NULL,
    total_points INTEGER NOT NULL DEFAULT 0,
    UNIQUE (lobby_id, user_id)
);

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
);

CREATE TABLE IF NOT EXISTS pvp_ready (
    lobby_id INTEGER NOT NULL REFERENCES pvp_lobbies(id) ON DELETE CASCADE,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    question_index INTEGER NOT NULL,
    ready_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (lobby_id, user_id, question_index)
);

CREATE TABLE IF NOT EXISTS pvp_history (
    id SERIAL PRIMARY KEY,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    quiz_name VARCHAR(80) NOT NULL,
    score INTEGER NOT NULL,
    placement INTEGER NOT NULL,
    player_count INTEGER NOT NULL,
    details_json TEXT NOT NULL DEFAULT '[]',
    played_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS pvp_created_history (
    id SERIAL PRIMARY KEY,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    quiz_name VARCHAR(80) NOT NULL,
    top3_json TEXT NOT NULL DEFAULT '[]',
    questions_json TEXT NOT NULL DEFAULT '[]',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

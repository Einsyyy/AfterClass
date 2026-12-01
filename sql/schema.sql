USE afterclass;

CREATE TABLE IF NOT EXISTS users (
    id INT PRIMARY KEY AUTO_INCREMENT,
    email VARCHAR(255) NOT NULL UNIQUE,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    points INT NOT NULL DEFAULT 0,
    xp INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS email_verifications (
    id INT PRIMARY KEY AUTO_INCREMENT,
    email VARCHAR(255) NOT NULL,
    code CHAR(6) NOT NULL,
    expires_at DATETIME NOT NULL,
    used TINYINT(1) NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS outfits (
    id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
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
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY unique_outfit_name (user_id, name),
    CONSTRAINT fk_outfits_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS campaign_correct (
    id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    question_key CHAR(64) NOT NULL,
    subject VARCHAR(32) NOT NULL,
    difficulty VARCHAR(16) NOT NULL,
    question_text TEXT NOT NULL,
    correct_answer VARCHAR(512) NOT NULL DEFAULT '',
    points_awarded INT NOT NULL,
    answered_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY unique_user_question (user_id, question_key),
    CONSTRAINT fk_campaign_correct_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS academic_attempts (
    user_id INT NOT NULL,
    lesson_id VARCHAR(64) NOT NULL,
    best_score INT NOT NULL DEFAULT 0,
    attempts INT NOT NULL DEFAULT 0,
    passed TINYINT(1) NOT NULL DEFAULT 0,
    PRIMARY KEY (user_id, lesson_id),
    CONSTRAINT fk_academic_attempts_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS academic_rewards (
    user_id INT NOT NULL,
    reward_key VARCHAR(80) NOT NULL,
    xp INT NOT NULL,
    coins INT NOT NULL,
    awarded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, reward_key),
    CONSTRAINT fk_academic_rewards_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

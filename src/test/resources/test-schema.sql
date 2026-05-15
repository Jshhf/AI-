DROP TABLE IF EXISTS conversation_message;
DROP TABLE IF EXISTS conversation;
DROP TABLE IF EXISTS analysis_report;
DROP TABLE IF EXISTS job_post;
DROP TABLE IF EXISTS resume_profile;
DROP TABLE IF EXISTS resume_file;
DROP TABLE IF EXISTS user_account;

CREATE TABLE user_account (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    display_name VARCHAR(128) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE resume_file (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    original_name VARCHAR(255) NOT NULL,
    stored_path VARCHAR(500) NOT NULL,
    content_type VARCHAR(128) NOT NULL,
    file_size BIGINT NOT NULL,
    parse_status VARCHAR(32) NOT NULL,
    raw_text CLOB,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE resume_profile (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    resume_file_id BIGINT NOT NULL,
    basic_info_json CLOB,
    education_json CLOB,
    skills_json CLOB,
    projects_json CLOB,
    internships_json CLOB,
    certificates_json CLOB,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE job_post (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    company VARCHAR(255),
    jd_text CLOB NOT NULL,
    keywords_json CLOB,
    hard_requirements_json CLOB,
    bonus_points_json CLOB,
    responsibilities_json CLOB,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE analysis_report (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    resume_file_id BIGINT NOT NULL,
    job_post_id BIGINT NOT NULL,
    score INT NOT NULL,
    keyword_matches_json CLOB,
    gaps_json CLOB,
    highlights_json CLOB,
    risks_json CLOB,
    suggestions_json CLOB,
    summary_text CLOB,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE conversation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    analysis_report_id BIGINT NOT NULL,
    title VARCHAR(128) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE conversation_message (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    conversation_id BIGINT NOT NULL,
    role VARCHAR(32) NOT NULL,
    content CLOB NOT NULL,
    tool_trace_json CLOB,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO user_account (username, password_hash, display_name)
VALUES ('demo', '$2a$10$m4lZG.bDBg/gNcuhSkVOx.RZ6xIXB52qO15pRajz0EY2/wqTtTxFu', '演示用户');

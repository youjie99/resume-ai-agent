CREATE TABLE IF NOT EXISTS interview_record (
    session_id VARCHAR(64) PRIMARY KEY,
    user_id BIGINT NOT NULL,
    resume_id BIGINT NOT NULL,
    position_name VARCHAR(255) DEFAULT '',
    status VARCHAR(32) NOT NULL,
    total_score INT DEFAULT NULL,
    session_json LONGTEXT NOT NULL,
    report_json LONGTEXT DEFAULT NULL,
    create_time DATETIME NOT NULL,
    update_time DATETIME NOT NULL,
    INDEX idx_interview_user_time (user_id, create_time),
    INDEX idx_interview_resume (resume_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

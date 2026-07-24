CREATE TABLE IF NOT EXISTS knowledge_document (
    id BIGINT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    source_name VARCHAR(255) NOT NULL,
    category VARCHAR(64) NOT NULL DEFAULT 'GENERAL',
    content_hash CHAR(64) NOT NULL,
    document_version INT NOT NULL DEFAULT 1,
    chunk_count INT NOT NULL DEFAULT 0,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    create_time DATETIME NOT NULL,
    update_time DATETIME NOT NULL,
    UNIQUE KEY uk_knowledge_user_hash (user_id, content_hash),
    INDEX idx_knowledge_user_status (user_id, status),
    INDEX idx_knowledge_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

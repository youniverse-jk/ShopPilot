-- document_key 表示政策谱系，document_no 表示一个可寻址的具体版本资源。
CREATE TABLE knowledge_document (
    id BIGINT NOT NULL AUTO_INCREMENT,
    document_no VARCHAR(32) NOT NULL,
    document_key VARCHAR(64) NOT NULL,
    title VARCHAR(200) NOT NULL,
    document_version VARCHAR(64) NOT NULL,
    category_code VARCHAR(32) NOT NULL,
    policy_type VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    safety_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    effective_date DATE NOT NULL,
    expiry_date DATE NULL,
    source VARCHAR(512) NOT NULL,
    content_markdown MEDIUMTEXT NOT NULL,
    content_checksum CHAR(64) NOT NULL,
    published_at TIMESTAMP(3) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_by_user_no VARCHAR(32) NOT NULL,
    updated_by_user_no VARCHAR(32) NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_knowledge_document_no UNIQUE (document_no),
    CONSTRAINT uk_knowledge_document_version UNIQUE (document_key, document_version),
    CONSTRAINT ck_knowledge_document_status CHECK (status IN ('DRAFT', 'PROCESSING', 'PUBLISHED', 'INACTIVE', 'FAILED')),
    CONSTRAINT ck_knowledge_safety_status CHECK (safety_status IN ('PENDING', 'PASSED', 'REJECTED')),
    CONSTRAINT ck_knowledge_document_dates CHECK (expiry_date IS NULL OR expiry_date > effective_date)
);

CREATE INDEX idx_knowledge_current ON knowledge_document (status, policy_type, category_code, effective_date, expiry_date);
CREATE INDEX idx_knowledge_lineage ON knowledge_document (document_key, effective_date DESC, id DESC);

CREATE TABLE knowledge_chunk (
    id BIGINT NOT NULL AUTO_INCREMENT,
    chunk_no VARCHAR(32) NOT NULL,
    document_id BIGINT NOT NULL,
    chunk_index INT NOT NULL,
    section_title VARCHAR(255) NOT NULL,
    content MEDIUMTEXT NOT NULL,
    content_checksum CHAR(64) NOT NULL,
    qdrant_point_id VARCHAR(64) NOT NULL,
    embedding_model VARCHAR(128) NOT NULL,
    embedding_dimension INT NOT NULL,
    metadata JSON NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_knowledge_chunk_no UNIQUE (chunk_no),
    CONSTRAINT uk_knowledge_chunk_index UNIQUE (document_id, chunk_index),
    CONSTRAINT uk_knowledge_qdrant_point UNIQUE (qdrant_point_id),
    CONSTRAINT fk_knowledge_chunk_document FOREIGN KEY (document_id) REFERENCES knowledge_document (id),
    CONSTRAINT ck_knowledge_chunk_index CHECK (chunk_index >= 0),
    CONSTRAINT ck_knowledge_embedding_dimension CHECK (embedding_dimension > 0)
);

CREATE INDEX idx_knowledge_chunk_document ON knowledge_chunk (document_id, chunk_index);

-- active_slot 使同一文档同一时刻最多存在一个会改变发布状态的任务。
CREATE TABLE knowledge_job (
    id BIGINT NOT NULL AUTO_INCREMENT,
    job_no VARCHAR(32) NOT NULL,
    document_id BIGINT NOT NULL,
    job_type VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'QUEUED',
    progress_current INT NOT NULL DEFAULT 0,
    progress_total INT NOT NULL DEFAULT 0,
    active_slot TINYINT NULL DEFAULT 1,
    error_code VARCHAR(64) NULL,
    error_summary VARCHAR(500) NULL,
    started_at TIMESTAMP(3) NULL,
    completed_at TIMESTAMP(3) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_knowledge_job_no UNIQUE (job_no),
    CONSTRAINT uk_knowledge_job_active UNIQUE (document_id, active_slot),
    CONSTRAINT fk_knowledge_job_document FOREIGN KEY (document_id) REFERENCES knowledge_document (id),
    CONSTRAINT ck_knowledge_job_type CHECK (job_type IN ('INGEST', 'PUBLISH', 'DEACTIVATE', 'REINDEX')),
    CONSTRAINT ck_knowledge_job_status CHECK (status IN ('QUEUED', 'RUNNING', 'SUCCEEDED', 'FAILED', 'CANCELLED')),
    CONSTRAINT ck_knowledge_job_progress CHECK (progress_current >= 0 AND progress_total >= 0 AND progress_current <= progress_total),
    CONSTRAINT ck_knowledge_job_active_slot CHECK (active_slot IS NULL OR active_slot = 1)
);

CREATE INDEX idx_knowledge_job_document ON knowledge_job (document_id, created_at DESC, id DESC);
CREATE INDEX idx_knowledge_job_queue ON knowledge_job (status, created_at, id);

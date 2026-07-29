CREATE TABLE agent_session (
    id BIGINT NOT NULL AUTO_INCREMENT,
    session_no VARCHAR(32) NOT NULL,
    owner_user_no VARCHAR(32) NOT NULL,
    channel VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    last_message_at TIMESTAMP(3) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_agent_session_no UNIQUE (session_no),
    CONSTRAINT ck_agent_session_status CHECK (status IN ('ACTIVE', 'CLOSED', 'ARCHIVED'))
);

CREATE INDEX idx_agent_session_owner ON agent_session (owner_user_no, updated_at DESC, id DESC);

-- content_ciphertext 保存可恢复密文；content_redacted 是允许进入日志/模型的最小化文本。
CREATE TABLE agent_message (
    id BIGINT NOT NULL AUTO_INCREMENT,
    message_no VARCHAR(32) NOT NULL,
    session_id BIGINT NOT NULL,
    run_id BIGINT NULL,
    role VARCHAR(16) NOT NULL,
    content_ciphertext TEXT NULL,
    content_redacted VARCHAR(4000) NOT NULL,
    content_hash CHAR(64) NOT NULL,
    encryption_key_version VARCHAR(32) NULL,
    model_visible BOOLEAN NOT NULL DEFAULT TRUE,
    token_count INT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_agent_message_no UNIQUE (message_no),
    CONSTRAINT fk_agent_message_session FOREIGN KEY (session_id) REFERENCES agent_session (id),
    CONSTRAINT ck_agent_message_role CHECK (role IN ('USER', 'ASSISTANT', 'SYSTEM', 'TOOL')),
    CONSTRAINT ck_agent_message_tokens CHECK (token_count IS NULL OR token_count >= 0)
);

CREATE INDEX idx_agent_message_session ON agent_message (session_id, created_at, id);
CREATE INDEX idx_agent_message_run ON agent_message (run_id, created_at, id);

CREATE TABLE agent_run (
    id BIGINT NOT NULL AUTO_INCREMENT,
    run_no VARCHAR(32) NOT NULL,
    session_id BIGINT NOT NULL,
    trigger_message_id BIGINT NOT NULL,
    assistant_message_id BIGINT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'RUNNING',
    current_node VARCHAR(128) NULL,
    intent VARCHAR(64) NULL,
    model_name VARCHAR(128) NULL,
    prompt_version VARCHAR(64) NULL,
    step_count INT NOT NULL DEFAULT 0,
    max_steps INT NOT NULL,
    input_tokens INT NOT NULL DEFAULT 0,
    output_tokens INT NOT NULL DEFAULT 0,
    last_error_code VARCHAR(64) NULL,
    started_at TIMESTAMP(3) NOT NULL,
    completed_at TIMESTAMP(3) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_agent_run_no UNIQUE (run_no),
    CONSTRAINT fk_agent_run_session FOREIGN KEY (session_id) REFERENCES agent_session (id),
    CONSTRAINT fk_agent_run_trigger_message FOREIGN KEY (trigger_message_id) REFERENCES agent_message (id),
    CONSTRAINT fk_agent_run_assistant_message FOREIGN KEY (assistant_message_id) REFERENCES agent_message (id),
    CONSTRAINT ck_agent_run_status CHECK (status IN ('RUNNING', 'WAITING_USER_INPUT', 'WAITING_USER_CONFIRMATION', 'WAITING_APPROVAL', 'COMPLETED', 'FAILED', 'CANCELLED')),
    CONSTRAINT ck_agent_run_steps CHECK (step_count >= 0 AND max_steps > 0 AND step_count <= max_steps),
    CONSTRAINT ck_agent_run_tokens CHECK (input_tokens >= 0 AND output_tokens >= 0)
);

CREATE INDEX idx_agent_run_session ON agent_run (session_id, started_at DESC, id DESC);
CREATE INDEX idx_agent_run_status ON agent_run (status, updated_at, id);

CREATE TABLE agent_step (
    id BIGINT NOT NULL AUTO_INCREMENT,
    run_id BIGINT NOT NULL,
    step_no INT NOT NULL,
    step_type VARCHAR(32) NOT NULL,
    node_name VARCHAR(128) NOT NULL,
    status VARCHAR(32) NOT NULL,
    input_summary VARCHAR(2000) NULL,
    output_summary VARCHAR(4000) NULL,
    error_code VARCHAR(64) NULL,
    duration_ms BIGINT NULL,
    started_at TIMESTAMP(3) NOT NULL,
    completed_at TIMESTAMP(3) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_agent_step_no UNIQUE (run_id, step_no),
    CONSTRAINT fk_agent_step_run FOREIGN KEY (run_id) REFERENCES agent_run (id),
    CONSTRAINT ck_agent_step_no CHECK (step_no > 0),
    CONSTRAINT ck_agent_step_type CHECK (step_type IN ('MODEL_CALL', 'TOOL_CALL', 'RETRIEVAL', 'ROUTING', 'USER_CONFIRMATION', 'APPROVAL', 'BUSINESS_EXECUTION', 'VERIFICATION', 'FINAL_RESPONSE')),
    CONSTRAINT ck_agent_step_status CHECK (status IN ('RUNNING', 'SUCCEEDED', 'FAILED', 'SKIPPED')),
    CONSTRAINT ck_agent_step_duration CHECK (duration_ms IS NULL OR duration_ms >= 0)
);

CREATE INDEX idx_agent_step_timeline ON agent_step (run_id, step_no);

CREATE TABLE agent_tool_call (
    id BIGINT NOT NULL AUTO_INCREMENT,
    tool_call_no VARCHAR(32) NOT NULL,
    run_id BIGINT NOT NULL,
    step_id BIGINT NULL,
    tool_name VARCHAR(128) NOT NULL,
    risk_level VARCHAR(16) NOT NULL DEFAULT 'LOW',
    input_redacted VARCHAR(4000) NULL,
    output_redacted VARCHAR(4000) NULL,
    status VARCHAR(32) NOT NULL,
    error_code VARCHAR(64) NULL,
    retryable BOOLEAN NOT NULL DEFAULT FALSE,
    state_changed BOOLEAN NOT NULL DEFAULT FALSE,
    duration_ms BIGINT NULL,
    started_at TIMESTAMP(3) NOT NULL,
    completed_at TIMESTAMP(3) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_agent_tool_call_no UNIQUE (tool_call_no),
    CONSTRAINT fk_agent_tool_call_run FOREIGN KEY (run_id) REFERENCES agent_run (id),
    CONSTRAINT fk_agent_tool_call_step FOREIGN KEY (step_id) REFERENCES agent_step (id),
    CONSTRAINT ck_agent_tool_risk CHECK (risk_level IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT ck_agent_tool_status CHECK (status IN ('RUNNING', 'SUCCEEDED', 'FAILED', 'CANCELLED')),
    CONSTRAINT ck_agent_tool_duration CHECK (duration_ms IS NULL OR duration_ms >= 0)
);

CREATE INDEX idx_agent_tool_call_run ON agent_tool_call (run_id, started_at, id);
CREATE INDEX idx_agent_tool_call_status ON agent_tool_call (status, started_at, id);

-- Operation 与审批可能独立拆库，使用业务号关联；run_id 仍是 Agent 服务内部物理外键。
CREATE TABLE agent_pending_operation (
    id BIGINT NOT NULL AUTO_INCREMENT,
    pending_no VARCHAR(32) NOT NULL,
    run_id BIGINT NOT NULL,
    operation_no VARCHAR(32) NULL,
    approval_no VARCHAR(32) NULL,
    wait_type VARCHAR(32) NOT NULL,
    resume_node VARCHAR(128) NOT NULL,
    resume_context JSON NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'WAITING',
    expires_at TIMESTAMP(3) NULL,
    resumed_at TIMESTAMP(3) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_agent_pending_no UNIQUE (pending_no),
    CONSTRAINT uk_agent_pending_operation UNIQUE (operation_no),
    CONSTRAINT fk_agent_pending_run FOREIGN KEY (run_id) REFERENCES agent_run (id),
    CONSTRAINT ck_agent_pending_wait_type CHECK (wait_type IN ('USER_CONFIRMATION', 'APPROVAL', 'USER_INPUT')),
    CONSTRAINT ck_agent_pending_status CHECK (status IN ('WAITING', 'RESUMED', 'EXPIRED', 'CANCELLED'))
);

CREATE INDEX idx_agent_pending_status_expiry ON agent_pending_operation (status, expires_at, id);
CREATE INDEX idx_agent_pending_run ON agent_pending_operation (run_id, status, id);
CREATE INDEX idx_agent_pending_approval ON agent_pending_operation (approval_no, status, id);

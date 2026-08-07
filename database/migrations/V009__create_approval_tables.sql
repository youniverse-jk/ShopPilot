CREATE TABLE approval_task (
    id BIGINT NOT NULL AUTO_INCREMENT,
    approval_no VARCHAR(32) NOT NULL,
    operation_no VARCHAR(32) NOT NULL,
    operation_type VARCHAR(64) NOT NULL,
    business_ref VARCHAR(128) NOT NULL,
    risk_level VARCHAR(16) NOT NULL,
    rule_codes JSON NOT NULL,
    operation_snapshot JSON NOT NULL,
    snapshot_hash CHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    applicant_user_no VARCHAR(32) NOT NULL,
    approver_user_no VARCHAR(32) NULL,
    decision_reason VARCHAR(1000) NULL,
    expires_at TIMESTAMP(3) NOT NULL,
    decided_at TIMESTAMP(3) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_approval_task_no UNIQUE (approval_no),
    CONSTRAINT uk_approval_task_operation UNIQUE (operation_no),
    CONSTRAINT ck_approval_risk_level CHECK (risk_level IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT ck_approval_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'EXPIRED', 'CANCELLED')),
    CONSTRAINT ck_approval_expiry CHECK (expires_at > created_at)
);

CREATE INDEX idx_approval_queue ON approval_task (status, risk_level, created_at, id);
CREATE INDEX idx_approval_expiry ON approval_task (status, expires_at, id);
CREATE INDEX idx_approval_applicant ON approval_task (applicant_user_no, created_at DESC, id DESC);
CREATE INDEX idx_approval_approver ON approval_task (approver_user_no, decided_at DESC, id DESC);

CREATE TABLE approval_event (
    id BIGINT NOT NULL AUTO_INCREMENT,
    approval_id BIGINT NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    actor_user_no VARCHAR(32) NULL,
    actor_type VARCHAR(32) NOT NULL,
    from_status VARCHAR(32) NULL,
    to_status VARCHAR(32) NOT NULL,
    reason VARCHAR(1000) NULL,
    occurred_at TIMESTAMP(3) NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_approval_event_task FOREIGN KEY (approval_id) REFERENCES approval_task (id)
);

CREATE INDEX idx_approval_event_timeline ON approval_event (approval_id, occurred_at, id);

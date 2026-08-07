-- 幂等记录先于所有写业务表创建，统一承接用户 API、内部工具和提供方回调的执行权。
CREATE TABLE idempotency_record (
    id BIGINT NOT NULL AUTO_INCREMENT,
    principal_type VARCHAR(32) NOT NULL,
    principal_ref VARCHAR(128) NOT NULL,
    operation_scope VARCHAR(160) NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    request_hash CHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'PROCESSING',
    response_status SMALLINT NULL,
    result_type VARCHAR(64) NULL,
    result_ref VARCHAR(128) NULL,
    failure_code VARCHAR(64) NULL,
    retryable BOOLEAN NOT NULL DEFAULT FALSE,
    expires_at TIMESTAMP(3) NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_idempotency_record UNIQUE (principal_type, principal_ref, operation_scope, idempotency_key),
    CONSTRAINT ck_idempotency_status CHECK (status IN ('PROCESSING', 'SUCCEEDED', 'FAILED')),
    CONSTRAINT ck_idempotency_response_status CHECK (response_status IS NULL OR (response_status >= 100 AND response_status <= 599)),
    CONSTRAINT ck_idempotency_expiry CHECK (expires_at > created_at)
);

CREATE INDEX idx_idempotency_cleanup ON idempotency_record (status, expires_at, id);
CREATE INDEX idx_idempotency_result ON idempotency_record (result_type, result_ref);

-- 统一写操作预览。business_ref/result_ref 是多态逻辑外键，不能建立物理 FK。
CREATE TABLE operation_preview (
    id BIGINT NOT NULL AUTO_INCREMENT,
    operation_no VARCHAR(32) NOT NULL,
    owner_user_no VARCHAR(32) NOT NULL,
    operation_type VARCHAR(64) NOT NULL,
    business_type VARCHAR(32) NOT NULL,
    business_ref VARCHAR(64) NOT NULL,
    preview_version INT NOT NULL DEFAULT 1,
    preview_snapshot JSON NOT NULL,
    snapshot_hash CHAR(64) NOT NULL,
    confirmation_token_hash CHAR(64) NOT NULL,
    token_issued_at TIMESTAMP(3) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'WAITING_USER_CONFIRMATION',
    expires_at TIMESTAMP(3) NOT NULL,
    confirmed_at TIMESTAMP(3) NULL,
    completed_at TIMESTAMP(3) NULL,
    result_type VARCHAR(64) NULL,
    result_ref VARCHAR(128) NULL,
    result_snapshot JSON NULL,
    failure_code VARCHAR(64) NULL,
    failure_retryable BOOLEAN NOT NULL DEFAULT FALSE,
    failure_summary VARCHAR(500) NULL,
    active_slot TINYINT NULL DEFAULT 1,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_operation_preview_no UNIQUE (operation_no),
    CONSTRAINT uk_operation_preview_active UNIQUE (owner_user_no, operation_type, business_type, business_ref, active_slot),
    CONSTRAINT ck_operation_preview_version CHECK (preview_version > 0 AND version >= 0),
    CONSTRAINT ck_operation_preview_status CHECK (status IN ('WAITING_USER_CONFIRMATION', 'CONFIRMED', 'WAITING_APPROVAL', 'PROCESSING', 'SUCCEEDED', 'FAILED', 'CANCELLED', 'EXPIRED')),
    CONSTRAINT ck_operation_preview_active_slot CHECK (active_slot IS NULL OR active_slot = 1),
    CONSTRAINT ck_operation_preview_expiry CHECK (expires_at > created_at)
);

CREATE INDEX idx_operation_owner_status ON operation_preview (owner_user_no, status, created_at DESC, id DESC);
CREATE INDEX idx_operation_expiry ON operation_preview (status, expires_at, id);
CREATE INDEX idx_operation_result ON operation_preview (result_type, result_ref);

-- 第一阶段一个订单项同一时间只允许一个活动售后申请；进入终态时 active_slot 必须置 NULL。
CREATE TABLE after_sales_request (
    id BIGINT NOT NULL AUTO_INCREMENT,
    after_sales_no VARCHAR(32) NOT NULL,
    owner_user_no VARCHAR(32) NOT NULL,
    order_no VARCHAR(32) NOT NULL,
    order_item_no VARCHAR(32) NOT NULL,
    operation_no VARCHAR(32) NOT NULL,
    type VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    reason_code VARCHAR(64) NOT NULL,
    quantity INT NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'CNY',
    requested_refund_amount DECIMAL(19, 2) NOT NULL DEFAULT 0,
    approved_refund_amount DECIMAL(19, 2) NULL,
    policy_document_no VARCHAR(32) NOT NULL,
    policy_version VARCHAR(64) NOT NULL,
    order_version_snapshot BIGINT NOT NULL,
    item_version_snapshot BIGINT NOT NULL,
    active_slot TINYINT NULL DEFAULT 1,
    submitted_at TIMESTAMP(3) NOT NULL,
    completed_at TIMESTAMP(3) NULL,
    cancelled_at TIMESTAMP(3) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_after_sales_no UNIQUE (after_sales_no),
    CONSTRAINT uk_after_sales_operation UNIQUE (operation_no),
    CONSTRAINT uk_after_sales_active_item UNIQUE (order_item_no, active_slot),
    CONSTRAINT ck_after_sales_type CHECK (type IN ('REFUND_ONLY', 'RETURN_AND_REFUND', 'EXCHANGE')),
    CONSTRAINT ck_after_sales_status CHECK (status IN ('DRAFT', 'WAITING_USER_CONFIRMATION', 'WAITING_APPROVAL', 'SUBMITTED', 'UNDER_REVIEW', 'APPROVED', 'REJECTED', 'WAITING_RETURN', 'RETURNING', 'REFUND_PROCESSING', 'COMPLETED', 'CANCELLED', 'FAILED')),
    CONSTRAINT ck_after_sales_quantity CHECK (quantity > 0),
    CONSTRAINT ck_after_sales_amount CHECK (requested_refund_amount >= 0 AND (approved_refund_amount IS NULL OR approved_refund_amount >= 0)),
    CONSTRAINT ck_after_sales_active_slot CHECK (active_slot IS NULL OR active_slot = 1)
);

CREATE INDEX idx_after_sales_owner ON after_sales_request (owner_user_no, created_at DESC, id DESC);
CREATE INDEX idx_after_sales_owner_status ON after_sales_request (owner_user_no, status, created_at DESC, id DESC);
CREATE INDEX idx_after_sales_order ON after_sales_request (order_no, created_at DESC, id DESC);
CREATE INDEX idx_after_sales_order_item_status ON after_sales_request (order_item_no, status, id);

CREATE TABLE after_sales_event (
    id BIGINT NOT NULL AUTO_INCREMENT,
    after_sales_id BIGINT NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    from_status VARCHAR(32) NULL,
    to_status VARCHAR(32) NOT NULL,
    operator_type VARCHAR(32) NOT NULL,
    operator_ref VARCHAR(128) NOT NULL,
    reason_code VARCHAR(64) NULL,
    user_visible_summary VARCHAR(500) NOT NULL,
    metadata JSON NULL,
    occurred_at TIMESTAMP(3) NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_after_sales_event_request FOREIGN KEY (after_sales_id) REFERENCES after_sales_request (id)
);

CREATE INDEX idx_after_sales_event_timeline ON after_sales_event (after_sales_id, occurred_at, id);

CREATE TABLE refund_record (
    id BIGINT NOT NULL AUTO_INCREMENT,
    refund_no VARCHAR(32) NOT NULL,
    after_sales_no VARCHAR(32) NOT NULL,
    order_no VARCHAR(32) NOT NULL,
    amount DECIMAL(19, 2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'CNY',
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    provider_code VARCHAR(32) NOT NULL,
    provider_request_no VARCHAR(128) NOT NULL,
    provider_refund_no VARCHAR(128) NULL,
    failure_code VARCHAR(64) NULL,
    retryable BOOLEAN NOT NULL DEFAULT FALSE,
    attempt_count INT NOT NULL DEFAULT 0,
    next_retry_at TIMESTAMP(3) NULL,
    succeeded_at TIMESTAMP(3) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_refund_record_no UNIQUE (refund_no),
    CONSTRAINT uk_refund_provider_request UNIQUE (provider_code, provider_request_no),
    CONSTRAINT uk_refund_provider_result UNIQUE (provider_code, provider_refund_no),
    CONSTRAINT ck_refund_amount CHECK (amount > 0),
    CONSTRAINT ck_refund_status CHECK (status IN ('PENDING', 'PROCESSING', 'SUCCEEDED', 'FAILED', 'CANCELLED')),
    CONSTRAINT ck_refund_attempt CHECK (attempt_count >= 0)
);

CREATE INDEX idx_refund_retry ON refund_record (status, retryable, next_retry_at, id);
CREATE INDEX idx_refund_after_sales ON refund_record (after_sales_no, created_at, id);
CREATE INDEX idx_refund_order ON refund_record (order_no, created_at, id);

-- 保存已验签回调的最小收件信息，避免未知业务号、重复事件和跨类型事件互相污染。
CREATE TABLE provider_callback_event (
    id BIGINT NOT NULL AUTO_INCREMENT,
    provider_code VARCHAR(32) NOT NULL,
    callback_type VARCHAR(32) NOT NULL,
    provider_event_no VARCHAR(128) NOT NULL,
    request_hash CHAR(64) NOT NULL,
    signature_verified BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(32) NOT NULL DEFAULT 'RECEIVED',
    business_type VARCHAR(32) NULL,
    business_ref VARCHAR(128) NULL,
    error_code VARCHAR(64) NULL,
    occurred_at TIMESTAMP(3) NULL,
    processed_at TIMESTAMP(3) NULL,
    received_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_provider_callback_event UNIQUE (provider_code, callback_type, provider_event_no),
    CONSTRAINT ck_provider_callback_type CHECK (callback_type IN ('REFUND', 'LOGISTICS')),
    CONSTRAINT ck_provider_callback_status CHECK (status IN ('RECEIVED', 'PROCESSED', 'IGNORED', 'FAILED'))
);

CREATE INDEX idx_provider_callback_business ON provider_callback_event (business_type, business_ref, received_at DESC);
CREATE INDEX idx_provider_callback_status ON provider_callback_event (status, received_at, id);

CREATE TABLE audit_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    trace_id VARCHAR(64) NOT NULL,
    actor_type VARCHAR(32) NOT NULL,
    actor_ref VARCHAR(128) NOT NULL,
    action VARCHAR(128) NOT NULL,
    resource_type VARCHAR(64) NOT NULL,
    resource_ref VARCHAR(128) NOT NULL,
    result_code VARCHAR(64) NOT NULL,
    risk_level VARCHAR(16) NOT NULL DEFAULT 'LOW',
    metadata JSON NULL,
    occurred_at TIMESTAMP(3) NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT ck_audit_risk_level CHECK (risk_level IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL'))
);

CREATE INDEX idx_audit_trace ON audit_log (trace_id, id);
CREATE INDEX idx_audit_resource ON audit_log (resource_type, resource_ref, occurred_at DESC, id DESC);
CREATE INDEX idx_audit_actor ON audit_log (actor_type, actor_ref, occurred_at DESC, id DESC);

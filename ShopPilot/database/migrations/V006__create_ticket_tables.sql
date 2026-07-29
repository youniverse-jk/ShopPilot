-- 工单域。dedupe_key 由应用按“用户 + 类型 + 关联订单/主题规则”规范化后计算 SHA-256。
CREATE TABLE customer_ticket (
    id BIGINT NOT NULL AUTO_INCREMENT,
    ticket_no VARCHAR(32) NOT NULL,
    owner_user_no VARCHAR(32) NOT NULL,
    order_no VARCHAR(32) NULL,
    operation_no VARCHAR(32) NOT NULL,
    type VARCHAR(32) NOT NULL,
    subject VARCHAR(120) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'OPEN',
    priority VARCHAR(16) NOT NULL DEFAULT 'NORMAL',
    assignee_user_no VARCHAR(32) NULL,
    dedupe_key CHAR(64) NOT NULL,
    active_slot TINYINT NULL DEFAULT 1,
    resolved_at TIMESTAMP(3) NULL,
    closed_at TIMESTAMP(3) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_customer_ticket_no UNIQUE (ticket_no),
    CONSTRAINT uk_customer_ticket_operation UNIQUE (operation_no),
    CONSTRAINT uk_customer_ticket_active UNIQUE (dedupe_key, active_slot),
    CONSTRAINT ck_customer_ticket_status CHECK (status IN ('OPEN', 'IN_PROGRESS', 'WAITING_USER', 'RESOLVED', 'CLOSED', 'CANCELLED')),
    CONSTRAINT ck_customer_ticket_priority CHECK (priority IN ('LOW', 'NORMAL', 'HIGH', 'URGENT')),
    CONSTRAINT ck_customer_ticket_active_slot CHECK (active_slot IS NULL OR active_slot = 1)
);

CREATE INDEX idx_customer_ticket_owner ON customer_ticket (owner_user_no, created_at DESC, id DESC);
CREATE INDEX idx_customer_ticket_owner_status ON customer_ticket (owner_user_no, status, created_at DESC, id DESC);
CREATE INDEX idx_customer_ticket_queue ON customer_ticket (status, priority, created_at, id);
CREATE INDEX idx_customer_ticket_order ON customer_ticket (order_no, status, id);
CREATE INDEX idx_customer_ticket_assignee ON customer_ticket (assignee_user_no, status, updated_at, id);

CREATE TABLE ticket_event (
    id BIGINT NOT NULL AUTO_INCREMENT,
    ticket_id BIGINT NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    from_status VARCHAR(32) NULL,
    to_status VARCHAR(32) NULL,
    actor_type VARCHAR(32) NOT NULL,
    actor_ref VARCHAR(128) NOT NULL,
    content VARCHAR(2000) NOT NULL,
    visibility VARCHAR(16) NOT NULL DEFAULT 'USER',
    occurred_at TIMESTAMP(3) NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_ticket_event_ticket FOREIGN KEY (ticket_id) REFERENCES customer_ticket (id),
    CONSTRAINT ck_ticket_event_visibility CHECK (visibility IN ('USER', 'INTERNAL'))
);

CREATE INDEX idx_ticket_event_timeline ON ticket_event (ticket_id, occurred_at, id);
CREATE INDEX idx_ticket_event_visibility ON ticket_event (ticket_id, visibility, occurred_at, id);

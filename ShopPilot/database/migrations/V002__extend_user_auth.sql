-- 用户与认证域。
-- user_no 先以可空列加入，兼容 V001 已存在的数据；业务启用前必须回填并在后续迁移收紧为 NOT NULL。
ALTER TABLE user_account ADD COLUMN user_no VARCHAR(32) NULL;
ALTER TABLE user_account ADD COLUMN display_name VARCHAR(128) NOT NULL DEFAULT '';
ALTER TABLE user_account ADD COLUMN last_login_at TIMESTAMP(3) NULL;
CREATE UNIQUE INDEX uk_user_account_user_no ON user_account (user_no);

CREATE TABLE user_role (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    role_code VARCHAR(32) NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_user_role UNIQUE (user_id, role_code),
    CONSTRAINT fk_user_role_user FOREIGN KEY (user_id) REFERENCES user_account (id),
    CONSTRAINT ck_user_role_code CHECK (role_code IN ('USER', 'CUSTOMER_SERVICE', 'APPROVER', 'KNOWLEDGE_ADMIN', 'ADMIN'))
);

CREATE TABLE auth_refresh_token (
    id BIGINT NOT NULL AUTO_INCREMENT,
    token_no VARCHAR(32) NOT NULL,
    user_id BIGINT NOT NULL,
    token_hash CHAR(64) NOT NULL,
    family_no VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    expires_at TIMESTAMP(3) NOT NULL,
    used_at TIMESTAMP(3) NULL,
    revoked_at TIMESTAMP(3) NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_auth_refresh_token_no UNIQUE (token_no),
    CONSTRAINT uk_auth_refresh_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_auth_refresh_user FOREIGN KEY (user_id) REFERENCES user_account (id),
    CONSTRAINT ck_auth_refresh_status CHECK (status IN ('ACTIVE', 'USED', 'REVOKED', 'EXPIRED')),
    CONSTRAINT ck_auth_refresh_lifecycle CHECK (expires_at > created_at)
);

CREATE INDEX idx_auth_refresh_family ON auth_refresh_token (family_no, status);
CREATE INDEX idx_auth_refresh_user_status ON auth_refresh_token (user_id, status, expires_at);

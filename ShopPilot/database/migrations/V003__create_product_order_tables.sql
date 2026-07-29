-- 商品、订单与下单快照。跨服务引用使用不可变业务号；内部 BIGINT 仅用于订单聚合内连接。
CREATE TABLE product_category (
    id BIGINT NOT NULL AUTO_INCREMENT,
    category_code VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    parent_id BIGINT NULL,
    after_sales_policy_type VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_product_category_code UNIQUE (category_code),
    CONSTRAINT fk_product_category_parent FOREIGN KEY (parent_id) REFERENCES product_category (id),
    CONSTRAINT ck_product_category_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX idx_product_category_parent ON product_category (parent_id, status);

CREATE TABLE product (
    id BIGINT NOT NULL AUTO_INCREMENT,
    product_no VARCHAR(32) NOT NULL,
    category_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    sale_price DECIMAL(19, 2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'CNY',
    status VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_product_no UNIQUE (product_no),
    CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES product_category (id),
    CONSTRAINT ck_product_price CHECK (sale_price >= 0),
    CONSTRAINT ck_product_status CHECK (status IN ('DRAFT', 'ACTIVE', 'INACTIVE'))
);

CREATE INDEX idx_product_category_status ON product (category_id, status, id);

CREATE TABLE shop_order (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_no VARCHAR(32) NOT NULL,
    owner_user_no VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    payment_status VARCHAR(32) NOT NULL,
    fulfillment_status VARCHAR(32) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'CNY',
    goods_amount DECIMAL(19, 2) NOT NULL,
    discount_amount DECIMAL(19, 2) NOT NULL DEFAULT 0,
    shipping_amount DECIMAL(19, 2) NOT NULL DEFAULT 0,
    paid_amount DECIMAL(19, 2) NOT NULL DEFAULT 0,
    refunded_amount DECIMAL(19, 2) NOT NULL DEFAULT 0,
    paid_at TIMESTAMP(3) NULL,
    delivered_at TIMESTAMP(3) NULL,
    closed_at TIMESTAMP(3) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_shop_order_no UNIQUE (order_no),
    CONSTRAINT ck_shop_order_status CHECK (status IN ('CREATED', 'PENDING_PAYMENT', 'PAID', 'WAITING_SHIPMENT', 'SHIPPED', 'DELIVERED', 'CANCELLED', 'CLOSED')),
    CONSTRAINT ck_shop_order_payment_status CHECK (payment_status IN ('UNPAID', 'PAID', 'PARTIALLY_REFUNDED', 'REFUNDED')),
    CONSTRAINT ck_shop_order_fulfillment_status CHECK (fulfillment_status IN ('UNFULFILLED', 'LABEL_CREATED', 'SHIPPED', 'DELIVERED', 'EXCEPTION')),
    CONSTRAINT ck_shop_order_amounts CHECK (
        goods_amount >= 0 AND discount_amount >= 0 AND shipping_amount >= 0
        AND paid_amount >= 0 AND refunded_amount >= 0 AND refunded_amount <= paid_amount
    )
);

CREATE INDEX idx_shop_order_owner_created ON shop_order (owner_user_no, created_at DESC, id DESC);
CREATE INDEX idx_shop_order_owner_status ON shop_order (owner_user_no, status, created_at DESC, id DESC);

CREATE TABLE order_item (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_item_no VARCHAR(32) NOT NULL,
    order_id BIGINT NOT NULL,
    product_no VARCHAR(32) NOT NULL,
    product_name_snapshot VARCHAR(255) NOT NULL,
    category_code_snapshot VARCHAR(64) NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(19, 2) NOT NULL,
    discount_amount DECIMAL(19, 2) NOT NULL DEFAULT 0,
    paid_amount DECIMAL(19, 2) NOT NULL,
    after_sales_quantity INT NOT NULL DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_order_item_no UNIQUE (order_item_no),
    CONSTRAINT fk_order_item_order FOREIGN KEY (order_id) REFERENCES shop_order (id),
    CONSTRAINT ck_order_item_quantity CHECK (quantity > 0 AND after_sales_quantity >= 0 AND after_sales_quantity <= quantity),
    CONSTRAINT ck_order_item_amounts CHECK (unit_price >= 0 AND discount_amount >= 0 AND paid_amount >= 0)
);

CREATE INDEX idx_order_item_order ON order_item (order_id, id);
CREATE INDEX idx_order_item_product ON order_item (product_no, id);

CREATE TABLE order_shipping_address (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    recipient_name_ciphertext VARCHAR(1024) NOT NULL,
    mobile_ciphertext VARCHAR(1024) NOT NULL,
    province VARCHAR(64) NOT NULL,
    city VARCHAR(64) NOT NULL,
    district VARCHAR(64) NOT NULL,
    address_detail_ciphertext VARCHAR(2048) NOT NULL,
    postal_code VARCHAR(16) NULL,
    encryption_key_version VARCHAR(32) NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_order_shipping_address_order UNIQUE (order_id),
    CONSTRAINT fk_order_shipping_address_order FOREIGN KEY (order_id) REFERENCES shop_order (id)
);

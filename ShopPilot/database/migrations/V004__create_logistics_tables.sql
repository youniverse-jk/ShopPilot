-- 物流域。order_no/order_item_no 是跨订单服务逻辑引用；物流域内部使用物理外键。
CREATE TABLE logistics_shipment (
    id BIGINT NOT NULL AUTO_INCREMENT,
    shipment_no VARCHAR(32) NOT NULL,
    order_no VARCHAR(32) NOT NULL,
    carrier_code VARCHAR(32) NOT NULL,
    tracking_no_ciphertext VARCHAR(1024) NOT NULL,
    tracking_no_hash CHAR(64) NOT NULL,
    encryption_key_version VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'LABEL_CREATED',
    estimated_delivery_at TIMESTAMP(3) NULL,
    picked_up_at TIMESTAMP(3) NULL,
    delivered_at TIMESTAMP(3) NULL,
    provider_updated_at TIMESTAMP(3) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_logistics_shipment_no UNIQUE (shipment_no),
    CONSTRAINT uk_logistics_carrier_tracking UNIQUE (carrier_code, tracking_no_hash),
    CONSTRAINT ck_logistics_shipment_status CHECK (status IN ('LABEL_CREATED', 'PICKED_UP', 'IN_TRANSIT', 'OUT_FOR_DELIVERY', 'DELIVERED', 'EXCEPTION'))
);

CREATE INDEX idx_logistics_shipment_order ON logistics_shipment (order_no, created_at, id);
CREATE INDEX idx_logistics_shipment_status ON logistics_shipment (status, updated_at, id);

CREATE TABLE logistics_shipment_item (
    id BIGINT NOT NULL AUTO_INCREMENT,
    shipment_id BIGINT NOT NULL,
    order_item_no VARCHAR(32) NOT NULL,
    quantity INT NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_logistics_shipment_item UNIQUE (shipment_id, order_item_no),
    CONSTRAINT fk_logistics_item_shipment FOREIGN KEY (shipment_id) REFERENCES logistics_shipment (id),
    CONSTRAINT ck_logistics_shipment_item_quantity CHECK (quantity > 0)
);

CREATE INDEX idx_logistics_item_order_item ON logistics_shipment_item (order_item_no, shipment_id);

CREATE TABLE logistics_event (
    id BIGINT NOT NULL AUTO_INCREMENT,
    shipment_id BIGINT NOT NULL,
    provider_event_id VARCHAR(128) NOT NULL,
    status VARCHAR(32) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    location VARCHAR(255) NULL,
    occurred_at TIMESTAMP(3) NOT NULL,
    raw_payload_checksum CHAR(64) NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_logistics_provider_event UNIQUE (shipment_id, provider_event_id),
    CONSTRAINT fk_logistics_event_shipment FOREIGN KEY (shipment_id) REFERENCES logistics_shipment (id),
    CONSTRAINT ck_logistics_event_status CHECK (status IN ('LABEL_CREATED', 'PICKED_UP', 'IN_TRANSIT', 'OUT_FOR_DELIVERY', 'DELIVERED', 'EXCEPTION'))
);

CREATE INDEX idx_logistics_timeline ON logistics_event (shipment_id, occurred_at DESC, id DESC);

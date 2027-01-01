CREATE TABLE customer (
    id          UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    shop_id     UUID          NOT NULL,
    code        VARCHAR(64)   NOT NULL,
    name        VARCHAR(255)  NOT NULL,
    phone       VARCHAR(15),
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_customer_shop_code UNIQUE (shop_id, code),
    CONSTRAINT fk_customer_shop FOREIGN KEY (shop_id) REFERENCES shop(id) ON DELETE CASCADE
);

CREATE INDEX idx_customer_shop_id_created_at ON customer(shop_id, created_at DESC);

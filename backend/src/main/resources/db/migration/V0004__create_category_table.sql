CREATE TABLE category (
    id          UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    shop_id     UUID          NOT NULL,
    name        VARCHAR(255)  NOT NULL,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_category_shop FOREIGN KEY (shop_id) REFERENCES shop(id),
    CONSTRAINT uq_category_id_shop UNIQUE (id, shop_id)
);

CREATE INDEX idx_category_shop_id ON category(shop_id);

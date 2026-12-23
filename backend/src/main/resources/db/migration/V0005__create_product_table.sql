CREATE TABLE product (
    id           UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    shop_id      UUID          NOT NULL,
    category_id  UUID,
    parent_id    UUID,
    code         VARCHAR(64)   NOT NULL,
    name         VARCHAR(255)  NOT NULL,
    description  TEXT,
    sale_price   BIGINT        NOT NULL,
    cost_price   BIGINT        NOT NULL,
    image_url    TEXT,
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_product_id_shop UNIQUE (id, shop_id),
    CONSTRAINT uq_product_shop_code UNIQUE (shop_id, code),
    CONSTRAINT fk_product_shop FOREIGN KEY (shop_id) REFERENCES shop(id),
    CONSTRAINT fk_product_category FOREIGN KEY (category_id, shop_id) REFERENCES category(id, shop_id),
    CONSTRAINT fk_product_parent FOREIGN KEY (parent_id, shop_id) REFERENCES product(id, shop_id),
    CONSTRAINT chk_product_parent_not_self CHECK (parent_id <> id),
    CONSTRAINT chk_product_price CHECK (sale_price >= 0 AND cost_price >= 0)
);

CREATE INDEX idx_product_category_id ON product(category_id);
CREATE INDEX idx_product_parent_id ON product(parent_id);

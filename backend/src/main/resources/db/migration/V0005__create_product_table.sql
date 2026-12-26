CREATE TABLE product (
    id                   UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    shop_id              UUID          NOT NULL,
    product_category_id  UUID,
    parent_id            UUID,
    unit_id              UUID,
    code                 VARCHAR(64)   NOT NULL,
    name                 VARCHAR(255)  NOT NULL,
    description          TEXT,
    sale_price           BIGINT        NOT NULL,
    cost_price           BIGINT        NOT NULL,
    image_url            TEXT,
    has_stock            BOOLEAN       NOT NULL DEFAULT TRUE,
    validate_stock       BOOLEAN       NOT NULL DEFAULT FALSE,
    min_stock            BIGINT,
    max_stock            BIGINT,
    created_at           TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_product_id_shop UNIQUE (id, shop_id),
    CONSTRAINT uq_product_shop_code UNIQUE (shop_id, code),
    CONSTRAINT fk_product_shop FOREIGN KEY (shop_id) REFERENCES shop(id) ON DELETE CASCADE,
    CONSTRAINT fk_product_product_category FOREIGN KEY (product_category_id, shop_id) REFERENCES product_category(id, shop_id),
    CONSTRAINT fk_product_parent FOREIGN KEY (parent_id, shop_id) REFERENCES product(id, shop_id),
    CONSTRAINT chk_product_parent_not_self CHECK (parent_id <> id),
    CONSTRAINT chk_product_price CHECK (sale_price >= 0 AND cost_price >= 0),
    CONSTRAINT chk_product_stock_limit CHECK (min_stock <= max_stock)
);

CREATE INDEX idx_product_product_category_id ON product(product_category_id);
CREATE INDEX idx_product_parent_id ON product(parent_id);
CREATE INDEX idx_product_unit_id ON product(unit_id);

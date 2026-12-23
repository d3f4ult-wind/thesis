CREATE TABLE product_unit (
    id               UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    shop_id          UUID          NOT NULL,
    product_id       UUID          NOT NULL,
    parent_id        UUID,
    name             VARCHAR(255)  NOT NULL,
    conversion_rate  INTEGER,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_product_unit_id_shop UNIQUE (id, shop_id),
    CONSTRAINT uq_product_unit_id_product UNIQUE (id, product_id),
    CONSTRAINT fk_product_unit_shop FOREIGN KEY (shop_id) REFERENCES shop(id) ON DELETE CASCADE,
    CONSTRAINT fk_product_unit_product FOREIGN KEY (product_id, shop_id) REFERENCES product(id, shop_id) ON DELETE CASCADE,
    CONSTRAINT fk_product_unit_parent FOREIGN KEY (parent_id, product_id) REFERENCES product_unit(id, product_id) ON DELETE CASCADE,
    CONSTRAINT chk_product_unit_parent_not_self CHECK (parent_id <> id),
    CONSTRAINT chk_product_unit_conversion_rate CHECK (
        (parent_id IS NULL AND conversion_rate IS NULL)
        OR (parent_id IS NOT NULL AND conversion_rate IS NOT NULL AND conversion_rate > 0))
);

CREATE UNIQUE INDEX uq_product_unit_root ON product_unit(product_id) WHERE parent_id IS NULL;
CREATE INDEX idx_product_unit_shop_id ON product_unit(shop_id);
CREATE INDEX idx_product_unit_product_id ON product_unit(product_id);
CREATE INDEX idx_product_unit_parent_id ON product_unit(parent_id);

ALTER TABLE product ADD CONSTRAINT fk_product_unit
    FOREIGN KEY (unit_id, shop_id) REFERENCES product_unit(id, shop_id) ON DELETE SET NULL (unit_id);

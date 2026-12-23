CREATE TABLE product_attribute (
    id          UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    shop_id     UUID          NOT NULL,
    product_id  UUID          NOT NULL,
    name        VARCHAR(255)  NOT NULL,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_product_attribute_id_shop UNIQUE (id, shop_id),
    CONSTRAINT fk_product_attribute_shop FOREIGN KEY (shop_id) REFERENCES shop(id) ON DELETE CASCADE,
    CONSTRAINT fk_product_attribute_product FOREIGN KEY (product_id, shop_id) REFERENCES product(id, shop_id) ON DELETE CASCADE
);

CREATE INDEX idx_product_attribute_shop_id ON product_attribute(shop_id);
CREATE INDEX idx_product_attribute_product_id ON product_attribute(product_id);

CREATE TABLE product_attribute_value (
    id            UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    shop_id       UUID          NOT NULL,
    attribute_id  UUID          NOT NULL,
    value         VARCHAR(255)  NOT NULL,
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_product_attribute_value_id_attribute UNIQUE (id, attribute_id),
    CONSTRAINT fk_product_attribute_value_shop FOREIGN KEY (shop_id) REFERENCES shop(id) ON DELETE CASCADE,
    CONSTRAINT fk_product_attribute_value_attribute FOREIGN KEY (attribute_id, shop_id) REFERENCES product_attribute(id, shop_id) ON DELETE CASCADE
);

CREATE INDEX idx_product_attribute_value_shop_id ON product_attribute_value(shop_id);
CREATE INDEX idx_product_attribute_value_attribute_id ON product_attribute_value(attribute_id);

CREATE TABLE product_attribute_link (
    product_id    UUID  NOT NULL,
    attribute_id  UUID  NOT NULL,
    value_id      UUID  NOT NULL,

    CONSTRAINT pk_product_attribute_link PRIMARY KEY (product_id, attribute_id),
    CONSTRAINT fk_product_attribute_link_product FOREIGN KEY (product_id) REFERENCES product(id) ON DELETE CASCADE,
    CONSTRAINT fk_product_attribute_link_attribute FOREIGN KEY (attribute_id) REFERENCES product_attribute(id) ON DELETE CASCADE,
    CONSTRAINT fk_product_attribute_link_value FOREIGN KEY (value_id, attribute_id) REFERENCES product_attribute_value(id, attribute_id) ON DELETE CASCADE
);

CREATE INDEX idx_product_attribute_link_attribute_id ON product_attribute_link(attribute_id);
CREATE INDEX idx_product_attribute_link_value_id ON product_attribute_link(value_id);

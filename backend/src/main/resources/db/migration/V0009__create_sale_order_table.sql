CREATE TABLE sale_order (
    id          UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    shop_id     UUID          NOT NULL,
    account_id  UUID          NOT NULL,
    code        VARCHAR(64)   NOT NULL,
    status      INTEGER       NOT NULL DEFAULT 0,
    customer_id UUID,
    discount    BIGINT        NOT NULL DEFAULT 0,
    paid_amount BIGINT        NOT NULL,
    debt_amount BIGINT        NOT NULL DEFAULT 0,
    note        VARCHAR(255),
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_sale_order_shop_code UNIQUE (shop_id, code),
    CONSTRAINT fk_sale_order_shop FOREIGN KEY (shop_id) REFERENCES shop(id) ON DELETE CASCADE,
    CONSTRAINT fk_sale_order_account FOREIGN KEY (account_id) REFERENCES account(id),
    CONSTRAINT fk_sale_order_customer FOREIGN KEY (customer_id) REFERENCES customer(id) ON DELETE SET NULL,
    CONSTRAINT chk_sale_order_status CHECK (status IN (0, 1, 2))
);

CREATE INDEX idx_sale_order_shop_id_created_at ON sale_order(shop_id, created_at DESC);
CREATE INDEX idx_sale_order_account_id ON sale_order(account_id);
CREATE INDEX idx_sale_order_customer_id ON sale_order(customer_id);

CREATE TABLE sale_order_product (
    id                  UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    sale_order_id       UUID          NOT NULL,
    product_id          UUID,
    product_code        VARCHAR(64)   NOT NULL,
    product_name        VARCHAR(255)  NOT NULL,
    product_sale_price  BIGINT        NOT NULL,
    product_cost_price  BIGINT        NOT NULL,
    product_quantity    BIGINT        NOT NULL,
    product_discount    BIGINT        NOT NULL DEFAULT 0,
    sort_order          INTEGER       NOT NULL,

    CONSTRAINT uq_sale_order_product UNIQUE (sale_order_id, product_id),
    CONSTRAINT fk_sale_order_product_sale_order FOREIGN KEY (sale_order_id) REFERENCES sale_order(id) ON DELETE CASCADE,
    CONSTRAINT fk_sale_order_product_product FOREIGN KEY (product_id) REFERENCES product(id) ON DELETE SET NULL,
    CONSTRAINT chk_sale_order_product_price CHECK (product_sale_price >= 0 AND product_cost_price >= 0),
    CONSTRAINT chk_sale_order_product_quantity CHECK (product_quantity > 0),
    CONSTRAINT chk_sale_order_product_discount CHECK (product_discount >= 0)
);

CREATE INDEX idx_sale_order_product_product_id ON sale_order_product(product_id);

CREATE TABLE stock (
    id             UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    shop_id        UUID          NOT NULL,
    product_id     UUID          NOT NULL,
    account_id     UUID          NOT NULL,
    sale_order_id  UUID,
    amount         BIGINT        NOT NULL,
    note           VARCHAR(255),
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_stock_shop FOREIGN KEY (shop_id) REFERENCES shop(id) ON DELETE CASCADE,
    CONSTRAINT fk_stock_product FOREIGN KEY (product_id, shop_id) REFERENCES product(id, shop_id) ON DELETE CASCADE,
    CONSTRAINT fk_stock_account FOREIGN KEY (account_id) REFERENCES account(id),
    CONSTRAINT fk_stock_sale_order FOREIGN KEY (sale_order_id) REFERENCES sale_order(id) ON DELETE CASCADE,
    CONSTRAINT chk_stock_amount CHECK (amount <> 0)
);

CREATE INDEX idx_stock_shop_id_created_at ON stock(shop_id, created_at DESC);
CREATE INDEX idx_stock_product_id_created_at ON stock(product_id, created_at DESC);
CREATE INDEX idx_stock_account_id ON stock(account_id);
CREATE INDEX idx_stock_sale_order_id ON stock(sale_order_id);

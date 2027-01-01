CREATE TABLE money (
    id             UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    shop_id        UUID         NOT NULL,
    object_id      UUID         NOT NULL,
    account_id     UUID         NOT NULL,
    sale_order_id  UUID,
    amount         BIGINT       NOT NULL,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_money_sale_order UNIQUE (sale_order_id),
    CONSTRAINT fk_money_shop FOREIGN KEY (shop_id) REFERENCES shop(id) ON DELETE CASCADE,
    CONSTRAINT fk_money_customer FOREIGN KEY (object_id) REFERENCES customer(id) ON DELETE CASCADE,
    CONSTRAINT fk_money_account FOREIGN KEY (account_id) REFERENCES account(id),
    CONSTRAINT fk_money_sale_order FOREIGN KEY (sale_order_id) REFERENCES sale_order(id) ON DELETE CASCADE,
    CONSTRAINT chk_money_amount CHECK (amount <> 0)
);

CREATE INDEX idx_money_shop_id ON money(shop_id);
CREATE INDEX idx_money_object_id_created_at ON money(object_id, created_at DESC);
CREATE INDEX idx_money_account_id ON money(account_id);

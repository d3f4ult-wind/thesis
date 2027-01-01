CREATE TABLE shop (
    id          UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(255)  NOT NULL,
    address     VARCHAR(500),
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE shop_account (
    shop_id     UUID          NOT NULL,
    account_id  UUID          NOT NULL,
    role_code   VARCHAR(32)   NOT NULL,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (shop_id, account_id),
    CONSTRAINT fk_shop_account_shop FOREIGN KEY (shop_id) REFERENCES shop(id) ON DELETE CASCADE,
    CONSTRAINT fk_shop_account_account FOREIGN KEY (account_id) REFERENCES account(id),
    CONSTRAINT chk_shop_account_role_code CHECK (role_code ~ '^[01]+$')
);

CREATE INDEX idx_shop_account_account_id ON shop_account(account_id);

CREATE TABLE shop (
    id          UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(255)  NOT NULL,
    owner_id    UUID          NOT NULL,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_shop_owner FOREIGN KEY (owner_id) REFERENCES account(id)
);

CREATE INDEX idx_shop_owner_id ON shop(owner_id);

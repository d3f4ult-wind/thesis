CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE TABLE action_history (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    shop_id     UUID         NOT NULL,
    account_id  UUID         NOT NULL,
    type        INTEGER      NOT NULL,
    action      TEXT         NOT NULL,
    detail      TEXT         NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_action_history_shop FOREIGN KEY (shop_id) REFERENCES shop(id) ON DELETE CASCADE,
    CONSTRAINT fk_action_history_account FOREIGN KEY (account_id) REFERENCES account(id)
);

CREATE INDEX idx_action_history_shop_id_created_at ON action_history(shop_id, created_at DESC);
CREATE INDEX idx_action_history_account_id ON action_history(account_id);
CREATE INDEX idx_action_history_action_trgm ON action_history USING GIN (LOWER(action) gin_trgm_ops);
CREATE INDEX idx_action_history_detail_trgm ON action_history USING GIN (LOWER(detail) gin_trgm_ops);

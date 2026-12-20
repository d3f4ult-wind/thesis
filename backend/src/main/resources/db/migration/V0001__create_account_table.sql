CREATE TABLE account (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    phone       VARCHAR(20)  NOT NULL UNIQUE,
    pw_hashed   VARCHAR(255) NOT NULL,
    role_code   VARCHAR(32)  NOT NULL,
    is_active   BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- role_code là string chỉ gồm 0 với 1
    CONSTRAINT chk_account_role_code_binary CHECK (role_code ~ '^[01]+$')
);

INSERT INTO account (phone, pw_hashed, role_code, is_active)
VALUES ('0987654321', '$2a$12$i5nblDGEvZH3qAbabzcRNOSj14/HvA0InytNrKdLbnAWLVdt9X27C', '1', TRUE);
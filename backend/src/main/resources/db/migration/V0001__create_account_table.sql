CREATE TABLE account (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(255) NOT NULL,
    phone       VARCHAR(20)  NOT NULL UNIQUE,
    pw_hashed   VARCHAR(255) NOT NULL,
    is_admin    BOOLEAN      NOT NULL DEFAULT FALSE,
    is_active   BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO account (name, phone, pw_hashed, is_admin, is_active)
VALUES ('Admin', '0987654321', '$2a$12$i5nblDGEvZH3qAbabzcRNOSj14/HvA0InytNrKdLbnAWLVdt9X27C', TRUE, TRUE);
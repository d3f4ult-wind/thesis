-- =====================================================================
-- V0001 – BẢNG TÀI KHOẢN ĐĂNG NHẬP (của bộ khung)
-- (refactor – REFACTOR.md R04, R07) Bộ khung viết bảng này cho PostgreSQL; dự án giữ MySQL 8 như bản gốc
-- nên viết lại ĐÚNG các cột đó theo cú pháp MySQL:
--   UUID PRIMARY KEY DEFAULT gen_random_uuid() -> CHAR(36) DEFAULT (UUID())  (UUID dạng chuỗi 36 ký tự;
--                                                bình thường Hibernate tự sinh – entity/account/Account)
--   TIMESTAMPTZ                                 -> DATETIME(6)
--   CHECK (role_code ~ '^[01]+$')               -> CHECK (role_code REGEXP '^[01]+$')
-- File này chưa từng chạy trên MySQL nên được phép viết lại; ĐÃ CHẠY trên máy rồi thì KHÔNG sửa nữa
-- (Flyway kiểm tra checksum) – muốn đổi thì thêm file V0005, V0006…
-- =====================================================================

CREATE TABLE account (
    id          CHAR(36)     NOT NULL DEFAULT (UUID()),
    phone       VARCHAR(20)  NOT NULL,
    pw_hashed   VARCHAR(255) NOT NULL,
    role_code   VARCHAR(32)  NOT NULL,
    is_active   BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_account PRIMARY KEY (id),
    CONSTRAINT uk_account_phone UNIQUE (phone),
    -- role_code là string chỉ gồm 0 với 1
    CONSTRAINT chk_account_role_code_binary CHECK (role_code REGEXP '^[01]+$')
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

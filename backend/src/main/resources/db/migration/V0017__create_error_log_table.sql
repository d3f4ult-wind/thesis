-- V0017 - Nhật ký lỗi hệ thống cho quản trị viên
-- Người dùng chỉ thấy "mã lỗi E-7K2M9P". Quản trị viên tra mã đó ở đây là biết hỏng chỗ nào.
CREATE TABLE error_log (
    id             UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    code           VARCHAR(16)   NOT NULL UNIQUE,
    account_id     UUID,                     -- ai đang dùng lúc lỗi, chưa đăng nhập thì để trống
    method         VARCHAR(10)   NOT NULL,
    path           VARCHAR(255)  NOT NULL,   -- chỉ ghi đường dẫn, không ghi dữ liệu người dùng gửi lên
    error_type     VARCHAR(255)  NOT NULL,
    message        TEXT,
    stack_trace    TEXT,
    resolved_at    TIMESTAMPTZ,              -- quản trị viên bấm "Đã xử lý"
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_error_log_account FOREIGN KEY (account_id) REFERENCES account(id) ON DELETE SET NULL
);
CREATE INDEX idx_error_log_created_at ON error_log(created_at DESC);
CREATE INDEX idx_error_log_account_id ON error_log(account_id);

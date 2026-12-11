-- =====================================================================
-- V0003 – MỞ RỘNG BẢNG account CỦA BỘ KHUNG CHO CỬA HÀNG (MySQL 8)
-- Chuyển từ V2__roles_and_pin.sql của dự án gốc – D15, REFACTOR.md R08, R09.
-- V0001 giữ đúng bảng của bộ khung; phần thêm cho cửa hàng tách ra đây (giống bản gốc: V1 tạo bảng, V2 thêm cột).
--
-- Bảng account sau migration này:
--   id CHAR(36) | phone (đăng nhập) | pw_hashed | role_code | is_active | created_at | updated_at   (bộ khung)
--   display_name | pin_hashed | seller_id                                                          (thêm mới)
-- =====================================================================

ALTER TABLE account
    ADD COLUMN display_name VARCHAR(50)  NULL AFTER phone,
    ADD COLUMN pin_hashed   VARCHAR(255) NULL,
    ADD COLUMN seller_id    BIGINT       NULL;

-- Tài khoản tạo trước migration này (nếu có) chưa có tên hiển thị -> tạm lấy số điện thoại, rồi mới đặt NOT NULL.
UPDATE account SET display_name = phone WHERE display_name IS NULL;
ALTER TABLE account MODIFY display_name VARCHAR(50) NOT NULL;

ALTER TABLE account
    -- Mỗi người bán gắn với tối đa 1 tài khoản; ADMIN không có người bán (NULL).
    ADD CONSTRAINT uk_account_seller UNIQUE (seller_id),
    ADD CONSTRAINT fk_account_seller FOREIGN KEY (seller_id) REFERENCES seller (id),
    -- role_code là chuỗi bit 3 vị trí ADMIN|OWNER|STAFF, mỗi tài khoản đúng 1 vai trò (REFACTOR.md R09):
    --   '100' = ADMIN, '010' = OWNER (chủ cửa hàng), '001' = STAFF (nhân viên).
    -- Nếu migration báo lỗi ở dòng này: bảng account đang có role_code khác 3 giá trị trên -> sửa tay rồi chạy lại.
    ADD CONSTRAINT ck_account_role_code_known CHECK (role_code IN ('100', '010', '001'));

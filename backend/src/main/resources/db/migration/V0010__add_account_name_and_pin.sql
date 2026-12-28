-- V0010 - Tên người dùng, mã PIN, và bỏ mật khẩu quản trị mặc định
--
-- Vì sao thêm file mới mà không sửa V0001: Flyway nhớ "dấu vân tay" của từng file đã chạy. Sửa file cũ thì máy nào
-- đã có dữ liệu sẽ báo lỗi và không khởi động được. Thêm file mới thì cả máy mới lẫn máy cũ đều lên được.

-- 1) Tên hiển thị: đơn hàng cần ghi "Mẹ bán", "Bố bán" chứ không phải một dãy số điện thoại
ALTER TABLE account ADD COLUMN name VARCHAR(100);
UPDATE account SET name = CASE WHEN is_admin THEN 'Quản trị viên' ELSE phone END;
ALTER TABLE account ALTER COLUMN name SET NOT NULL;
ALTER TABLE account ADD CONSTRAINT chk_account_name CHECK (BTRIM(name) <> '');

-- 2) Mã PIN (đã băm) để đổi người nhanh trên máy tính chung của quán
ALTER TABLE account ADD COLUMN pin_hashed VARCHAR(255);
-- Quản trị viên không có PIN: nếu có thì chỉ cần dò 4 số là vào được chỗ quản lý tài khoản
ALTER TABLE account ADD CONSTRAINT chk_account_admin_no_pin CHECK (NOT is_admin OR pin_hashed IS NULL);

-- 3) V0001 tạo sẵn tài khoản 0987654321 với mật khẩu ai đọc code cũng biết.
--    Chưa ai dùng tới thì xoá. Đã có dữ liệu dính vào thì thay mật khẩu bằng '!' (không phải chuỗi băm nên không
--    mật khẩu nào khớp). Lúc khởi động, AdminInitializer sẽ tạo tài khoản quản trị theo APP_ADMIN_PHONE trong file .env.
DELETE FROM account a
WHERE a.phone = '0987654321'
  AND a.pw_hashed = '$2a$12$i5nblDGEvZH3qAbabzcRNOSj14/HvA0InytNrKdLbnAWLVdt9X27C'
  AND NOT EXISTS (SELECT 1 FROM shop_account s WHERE s.account_id = a.id)
  AND NOT EXISTS (SELECT 1 FROM action_history h WHERE h.account_id = a.id)
  AND NOT EXISTS (SELECT 1 FROM sale_order o WHERE o.account_id = a.id)
  AND NOT EXISTS (SELECT 1 FROM stock k WHERE k.account_id = a.id);
UPDATE account SET pw_hashed = '!'
WHERE phone = '0987654321'
  AND pw_hashed = '$2a$12$i5nblDGEvZH3qAbabzcRNOSj14/HvA0InytNrKdLbnAWLVdt9X27C';

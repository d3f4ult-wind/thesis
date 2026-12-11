-- =====================================================================
-- TÀI KHOẢN DEMO (D15) – chỉ nạp với profile demo (CSDL qlbh_thesis_demo – REFACTOR.md R18). KHÔNG dùng cho cửa hàng thật.
-- Thay V902__demo_users.sql của dự án gốc (bảng app_user không còn, nay là bảng account của bộ khung): GIỮ NGUYÊN mật khẩu / PIN (cùng chuỗi băm BCrypt,
-- bỏ tiền tố "{bcrypt}" vì bộ khung dùng BCryptPasswordEncoder trực tiếp – shared/encrypt/Encrypt).
-- Đăng nhập bằng SỐ ĐIỆN THOẠI (bộ khung – REFACTOR.md R08):
--
--   SĐT đăng nhập | Mật khẩu    | PIN  | Vai trò (role_code) | Người bán     | (tên đăng nhập cũ)
--   0900000000    | admin123    | –    | ADMIN  ('100')      | –             | admin
--   0900000001    | bo123       | 1111 | OWNER  ('010')      | Bố            | bo
--   0900000002    | me123       | 2222 | OWNER  ('010')      | Mẹ            | me
--   0900000003    | con123      | 3333 | OWNER  ('010')      | Con gái       | con
--   0900000004    | nhanvien123 | 4444 | STAFF  ('001')      | Nhân viên A   | nhanvien
--
-- id cố định (UUID) để dễ tra khi thử API. Vì đã có tài khoản, InitialDataRunner (tạo ADMIN từ biến môi trường)
-- sẽ bỏ qua ở chế độ demo.
-- =====================================================================

-- Người bán mới cho tài khoản nhân viên (Bố, Mẹ, Con gái đã có từ V0900)
INSERT INTO seller (name) VALUES ('Nhân viên A');

INSERT INTO account (id, phone, pw_hashed, role_code, is_active, display_name, pin_hashed, seller_id) VALUES ('00000000-0000-0000-0000-000000000000', '0900000000', '$2b$10$eno3T9rEJXCJzgfHwbWsPuDlZzGP40iBaP3SkCHI9v9jwjXpVpFnu', '100', TRUE, 'Quản trị viên', NULL, NULL);
INSERT INTO account (id, phone, pw_hashed, role_code, is_active, display_name, pin_hashed, seller_id) VALUES ('00000000-0000-0000-0000-000000000001', '0900000001', '$2b$10$HW9q7N1uabi5qY7EPjQoqO.RDkgYeYftrgYyamEZVA9xkW9esr53O', '010', TRUE, 'Bố', '$2b$10$XsfCbgqJQ1r5/KrWeseIv.HZNeb.bc8eiKH5yaOqie8lCHU.nfQte', (SELECT id FROM seller WHERE name = 'Bố'));
INSERT INTO account (id, phone, pw_hashed, role_code, is_active, display_name, pin_hashed, seller_id) VALUES ('00000000-0000-0000-0000-000000000002', '0900000002', '$2b$10$uoJnlROQzYOLulcVdcFWX.82cWfRk2/VIVhXZD0boGgILLvYVuMb2', '010', TRUE, 'Mẹ', '$2b$10$0IZWLLh/I53ZgKP9h2gHu.3LWW9BgHmz1LMInIz39lVMm91AsuHDS', (SELECT id FROM seller WHERE name = 'Mẹ'));
INSERT INTO account (id, phone, pw_hashed, role_code, is_active, display_name, pin_hashed, seller_id) VALUES ('00000000-0000-0000-0000-000000000003', '0900000003', '$2b$10$V1gUoCra94sSfHCwoAGC5Oo7ZWx6ff9e1zucCuj.KONHATDCSDkKq', '010', TRUE, 'Con gái', '$2b$10$Vs9zgU274L6uPmbU8eDrxujWkTMGjR6VapbZWEQwVbwJmvwTyIZ1G', (SELECT id FROM seller WHERE name = 'Con gái'));
INSERT INTO account (id, phone, pw_hashed, role_code, is_active, display_name, pin_hashed, seller_id) VALUES ('00000000-0000-0000-0000-000000000004', '0900000004', '$2b$10$yyKwd6ofQN6wPgr4h4hnTO6tvgyX2.VgOze/EB8fBMxVt6/UoGpde', '001', TRUE, 'Nhân viên A', '$2b$10$WwoZzn9Lq18z42uYtWOJdehBho4pdA2QAl/xZmIsMR3uHOrUobI2K', (SELECT id FROM seller WHERE name = 'Nhân viên A'));

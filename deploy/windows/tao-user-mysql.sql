-- =====================================================================================
-- tao-user-mysql.sql – tạo CSDL qlbh + 2 tài khoản MySQL ÍT QUYỀN cho CÁCH 1 (máy tính ở quán)
--
--   qlbh_app    : tài khoản của ỨNG DỤNG – toàn quyền nhưng CHỈ trên CSDL qlbh (Flyway cần tạo/sửa bảng).
--   qlbh_backup : tài khoản của SAO LƯU – chỉ ĐỌC (mysqldump), không sửa/xoá được gì.
-- Cả hai chỉ đăng nhập được từ chính máy này ('localhost'), máy khác trong Wi-Fi không đăng nhập được.
-- Không dùng root cho ứng dụng: nếu ứng dụng bị lỗ hổng, kẻ tấn công không phá được các CSDL khác/tài khoản MySQL.
--
-- CÁCH CHẠY (1 lần, sau khi cài MySQL 8.4):
--   1) Chép file này vào C:\QLBH\ và THAY 2 mật khẩu DOI_... bên dưới (chỉ dùng chữ + số, 16 ký tự trở lên).
--   2) Mở PowerShell, chạy (nhập mật khẩu root khi được hỏi):
--        & "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe" -u root -p -e "source C:/QLBH/tao-user-mysql.sql"
--   3) Chạy xong: XOÁ mật khẩu trong file này (hoặc xoá file) – mật khẩu đã nằm trong MySQL.
-- Chạy lại nhiều lần không sao: IF NOT EXISTS bỏ qua thứ đã có (nhưng KHÔNG đổi mật khẩu của tài khoản đã có).
-- =====================================================================================

-- CSDL với bảng mã utf8mb4 (đủ mọi ký tự tiếng Việt và emoji). Bảng bên trong do Flyway tạo khi ứng dụng chạy lần đầu.
CREATE DATABASE IF NOT EXISTS qlbh CHARACTER SET utf8mb4;

-- Tài khoản ứng dụng. ALL PRIVILEGES ON qlbh.* = mọi quyền trên các bảng của qlbh, KHÔNG gồm quyền cấp quyền cho người khác.
CREATE USER IF NOT EXISTS 'qlbh_app'@'localhost' IDENTIFIED BY 'DOI_MAT_KHAU_QLBH_APP';
GRANT ALL PRIVILEGES ON qlbh.* TO 'qlbh_app'@'localhost';

-- Tài khoản sao lưu: quyền tối thiểu mysqldump cần (SELECT đọc dữ liệu, SHOW VIEW, TRIGGER, LOCK TABLES).
CREATE USER IF NOT EXISTS 'qlbh_backup'@'localhost' IDENTIFIED BY 'DOI_MAT_KHAU_QLBH_BACKUP';
GRANT SELECT, SHOW VIEW, TRIGGER, LOCK TABLES ON qlbh.* TO 'qlbh_backup'@'localhost';

-- In ra quyền vừa cấp để kiểm tra bằng mắt.
SHOW GRANTS FOR 'qlbh_app'@'localhost';
SHOW GRANTS FOR 'qlbh_backup'@'localhost';

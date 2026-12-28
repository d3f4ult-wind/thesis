#!/bin/bash
# TẠO TÀI KHOẢN DATABASE RIÊNG CHO APP. PostgreSQL chỉ chạy file này đúng một lần, lúc database còn trống tinh.
#
# Để làm gì: tài khoản POSTGRES_USER là chủ các bảng, tắt được trigger giữ sổ kho. App chạy hằng ngày mà dùng tài khoản đó
# thì lỡ app bị chiếm là xóa được cả sổ. Tài khoản tạo ở đây chỉ đọc, thêm, sửa dữ liệu, không đụng được vào cấu trúc bảng.
#
# Không đặt POSTGRES_APP_USER thì bỏ qua, app dùng chung POSTGRES_USER.
# File này phải xuống dòng kiểu Linux (LF), đã khai báo trong backend/.gitattributes.

if [ -n "${POSTGRES_APP_USER:-}" ]; then
    # -v ten=gia_tri rồi :"ten" và :'ten' trong câu lệnh: psql tự thêm dấu nháy đúng chỗ, mật khẩu có ký tự lạ cũng không hỏng
    psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" \
        -v app_user="$POSTGRES_APP_USER" -v app_password="$POSTGRES_APP_PASSWORD" <<'EOSQL'
CREATE ROLE :"app_user" LOGIN PASSWORD :'app_password' NOSUPERUSER NOCREATEDB NOCREATEROLE;
GRANT USAGE ON SCHEMA public TO :"app_user";
-- Bảng chưa có ở thời điểm này (Flyway tạo sau), nên phải dặn trước: bảng nào tạo về sau cũng cấp quyền như vậy
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO :"app_user";
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT USAGE, SELECT ON SEQUENCES TO :"app_user";
EOSQL
fi

#!/bin/bash
# =============================================================================
# lab/chup-api.sh — GỌI THẲNG API BẰNG curl, ĐÓNG VAI NGƯỜI PHÁ (bài B16)
# -----------------------------------------------------------------------------
# Cần: máy chủ đang chạy ở cổng 3000 với database mẫu "mot_ngay" (tài khoản Tí, Mẹ tạo từ lab/mot-ngay-o-quan.sql).
# Ghi ra lab/out/b16-api-*.txt. Trong bài, vé của Tí được cất sẵn ở biến $VE_TI, mã cửa hàng ở $QUAN,
# nên câu lệnh in ra không có vé hay mật khẩu thật.
# Dùng: MK_TI="mật khẩu của Tí" bash lab/chup-api.sh
# =============================================================================
DIR=$(cd "$(dirname "$0")" && pwd); source "$DIR/moi-truong.sh"
OUT=$DIR/out; API=${API:-http://localhost:3000}
QUAN=$($PSQL -d "$DB" -qAt -c "SELECT id FROM shop LIMIT 1")
VE_TI=$(curl -s -X POST "$API/auth/login" -H 'Content-Type: application/json' \
  -d "{\"phone\":\"0912000003\",\"password\":\"$MK_TI\"}" | python3 -c 'import json,sys; print(json.load(sys.stdin)["access_token"])')
[ -n "$VE_TI" ] || { echo "Không đăng nhập được bằng tài khoản Tí"; exit 1; }
export QUAN VE_TI
NGAY=$($PSQL -d "$DB" -qAt -c "SELECT max(created_at AT TIME ZONE 'Asia/Ho_Chi_Minh')::date FROM sale_order"); export NGAY
# Ghi lại câu lệnh đúng như người học gõ, rồi chạy thật
cap() { { echo "\$ $2"; bash -c "$2" 2>&1; echo; } > "$OUT/$1.txt"; }
cap b16-api-khongve "curl -s -w ' (%{http_code})' \"http://localhost:3000/statistic/revenue?shop_id=\$QUAN&from_date=\$NGAY&to_date=\$NGAY\""
cap b16-api-nhanvien "curl -s -w ' (%{http_code})' -H \"Authorization: Bearer \$VE_TI\" \"http://localhost:3000/statistic/revenue?shop_id=\$QUAN&from_date=\$NGAY&to_date=\$NGAY\""
cap b16-api-vesua "curl -s -w ' (%{http_code})' -H \"Authorization: Bearer \${VE_TI}x\" \"http://localhost:3000/product/category?shop_id=\$QUAN\""
cap b16-api-dungve "curl -s -o /dev/null -w '(%{http_code})' -H \"Authorization: Bearer \$VE_TI\" \"http://localhost:3000/product/category?shop_id=\$QUAN\""
cap b16-api-trangla "curl -s -w ' (%{http_code})' -H 'Origin: http://trang-la.vn' -H \"Authorization: Bearer \$VE_TI\" \"http://localhost:3000/product/category?shop_id=\$QUAN\""

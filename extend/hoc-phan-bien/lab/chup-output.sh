#!/bin/bash
# =============================================================================
# lab/chup-output.sh — CHỤP OUTPUT THẬT CHO MỤC TERMINAL CỦA BỘ HỌC
# -----------------------------------------------------------------------------
# Mỗi lệnh ghi ra lab/out/<tên>.txt: dòng đầu "$ lệnh", các dòng sau là output thật.
# Sau đó tools/nap-output.py chèn các dòng này vào data/ ở chỗ ghi "@@tên@@", nên output trong bài không gõ tay.
#   capsql <tên> "<SQL>"   chạy SQL trên database mot_ngay
#   capcmd <tên> "<lệnh>"  chạy lệnh chỉ ĐỌC (grep, ls, wc…) ở thư mục gốc dự án
# Dùng: bash lab/chup-output.sh && python3 tools/nap-output.py && node tools/validate.js
# =============================================================================
DIR=$(cd "$(dirname "$0")" && pwd); source "$DIR/moi-truong.sh"
OUT=$DIR/out; mkdir -p "$OUT"
capsql() { { echo "\$ $2"; $PSQL -d "$DB" -c "$2" 2>&1; } > "$OUT/$1.txt" || true; }
capcmd() { { echo "\$ $2"; (cd "$SRC" && bash -c "$2") 2>&1; } > "$OUT/$1.txt" || true; }
# PostgreSQL chưa bật thì dừng, không ghi đè output cũ bằng câu báo lỗi kết nối
$PSQL -d "$DB" -c "SELECT 1" >/dev/null 2>&1 || { echo "Chưa nối được PostgreSQL (database $DB)"; exit 1; }
JAVA=backend/src/main/java/com/thesis/backend

# ---- N1: các trang, menu, chỗ chặn quyền, giỏ hàng ----
capcmd n1-trang   "find frontend/app -name page.tsx | sort"
capcmd n1-menu    "grep -n \"label:\" frontend/components/shops/shop-shell.tsx"
capcmd n1-hoadon  "grep -n \"print/order\" frontend/lib/sales.ts"
capcmd n1-chan    "grep -n getManagedShop $JAVA/service/statistic/StatisticService.java"
capcmd n1-gio     "grep -n localStorage frontend/lib/cart.ts"
# ---- N2: mở từng bảng của "một ngày ở quán" ----
capsql n2-hang    "SELECT code, name, sale_price, cost_price FROM product ORDER BY code;"
capsql n2-don     "SELECT code, total_amount, paid_amount, status FROM sale_order ORDER BY code;"
capsql n2-dong    "SELECT d.product_name, d.product_quantity, d.product_sale_price, d.product_unit_price, d.product_cost_price FROM sale_order_product d JOIN sale_order o ON o.id = d.sale_order_id ORDER BY o.code, d.sort_order;"
capsql n2-sokho   "SELECT seq, type, amount, balance, note FROM stock ORDER BY seq;"
capsql n2-ton     "SELECT p.name, SUM(s.amount) AS ton FROM stock s JOIN product p ON p.id = s.product_id GROUP BY p.name ORDER BY p.name DESC;"
capsql n2-giavon  "SELECT SUM(d.product_quantity * d.product_cost_price) AS gia_von FROM sale_order_product d JOIN sale_order o ON o.id = d.sale_order_id WHERE o.status = 1;"
capsql n2-nhatky  "SELECT account_name, action FROM action_history ORDER BY created_at;"
# ---- N3: cố tình phá luật, bốn câu đầu PHẢI báo lỗi nên không câu nào làm đổi dữ liệu ----
capsql n3-xoa     "DELETE FROM stock;"
capsql n3-tra-qua "UPDATE sale_order SET paid_amount = 9999999 WHERE code = 'DH000001';"
capsql n3-giam-am "UPDATE sale_order SET discount = -1000000 WHERE code = 'DH000001';"
capsql n3-nhatky  "UPDATE action_history SET account_name = 'Tí';"
capsql n3-lech    "SELECT * FROM (SELECT seq, balance, SUM(amount) OVER (PARTITION BY product_id ORDER BY seq) AS cong_don FROM stock) x WHERE balance <> cong_don;"
# ---- B4: tài khoản, vai trò, mật khẩu băm. Câu cuối PHẢI báo lỗi ----
capsql b4-taikhoan  "SELECT name, phone, is_admin, is_active FROM account ORDER BY created_at;"
capsql b4-vaitro    "SELECT a.name, s.role_code FROM shop_account s JOIN account a ON a.id = s.account_id ORDER BY s.role_code DESC;"
capsql b4-matkhau   "SELECT name, left(pw_hashed, 20) AS dau, length(pw_hashed) AS dai FROM account ORDER BY created_at;"
capsql b4-pin-admin "UPDATE account SET pin_hashed = 'x' WHERE is_admin;"
# ---- B5: che giá nhập, dặn AI, chặn lọc theo giá nhập ----
capcmd b5-che  "grep -n HIDE_AFTER frontend/components/products/use-cost-reveal.ts"
capcmd b5-ai   "grep -n \"trong ảnh\" $JAVA/service/ai/ProductAiService.java"
capcmd b5-loc  "grep -rn checkCostFilter $JAVA/service"
# ---- B6: sáu bước lưu đơn, làm tròn, còn nợ. Câu cuối PHẢI báo lỗi ----
capcmd b6-buoc      "grep -n \"// Bước\" $JAVA/service/sale/SaleOrderService.java"
capcmd b6-tron      "grep -n HALF_UP $JAVA/shared/util/Money.java"
capsql b6-don       "SELECT code, goods_total, discount, total_amount, paid_amount, total_amount - paid_amount AS con_no FROM sale_order ORDER BY code;"
capsql b6-thanhtien "UPDATE sale_order_product SET line_total = 1 WHERE product_unit_price = 300000;"
# ---- B7: dòng khóa và danh sách ca kiểm thử (output hai cửa sổ psql: lab/thi-nghiem-khoa.sh) ----
capcmd b7-lock "grep -n -A 2 PESSIMISTIC_WRITE $JAVA/repository/product/ProductRepository.java"
capcmd b7-test "grep -n \"DisplayName(\" backend/src/test/java/com/thesis/backend/service/sale/SaleOrderServiceTest.java"
# ---- B8: sổ kho của một món, phiếu nhập. Câu cuối PHẢI báo lỗi ----
capsql b8-so    "SELECT s.seq, s.type, s.amount, s.balance, a.name FROM stock s JOIN product p ON p.id = s.product_id JOIN account a ON a.id = s.account_id WHERE p.code = 'SP000001' ORDER BY s.seq;"
capsql b8-phieu "SELECT r.code, r.total_amount, d.product_name, d.quantity, d.cost_price FROM stock_receipt r JOIN stock_receipt_product d ON d.stock_receipt_id = r.id;"
capsql b8-gian  "INSERT INTO stock (shop_id, product_id, account_id, type, amount, balance) SELECT shop_id, product_id, account_id, 1, 5, 17 FROM stock LIMIT 1;"
# ---- B9: không có bảng doanh thu, cộng từ đơn, chia giảm giá, giờ Việt Nam ----
capsql b9-bang "SELECT table_name FROM information_schema.tables WHERE table_schema = 'public' AND table_name LIKE '%revenue%';"
capsql b9-tong "SELECT count(*) AS so_don, sum(total_amount) AS doanh_thu, sum(paid_amount) AS da_thu FROM sale_order WHERE status = 1;"
capsql b9-sai  "SELECT count(*) AS so_don, sum(total_amount) AS doanh_thu FROM sale_order;"
capsql b9-chia "SELECT d.product_name, d.line_total, round(20000 * sum(d.line_total) OVER (ORDER BY d.sort_order) / 1580000) AS giam_cong_don FROM sale_order_product d JOIN sale_order o ON o.id = d.sale_order_id WHERE o.code = 'DH000001';"
capsql b9-gio  "SELECT timestamptz '2026-12-28 06:30+07' AT TIME ZONE 'UTC' AS gio_utc, timestamptz '2026-12-28 06:30+07' AT TIME ZONE 'Asia/Ho_Chi_Minh' AS gio_viet_nam;"
# ---- B10: bảng, ràng buộc. Hai câu cuối PHẢI báo lỗi ----
capsql b10-bang  "SELECT table_name FROM information_schema.tables WHERE table_schema = 'public' AND table_type = 'BASE TABLE' ORDER BY table_name;"
capsql b10-check "SELECT conrelid::regclass AS bang, count(*) AS so_check FROM pg_constraint WHERE contype = 'c' AND connamespace = 'public'::regnamespace GROUP BY 1 ORDER BY 2 DESC, 1;"
capsql b10-fk    "SELECT conname, pg_get_constraintdef(oid) AS dinh_nghia FROM pg_constraint WHERE conrelid = 'stock'::regclass AND contype = 'f' ORDER BY 1;"
capsql b10-xoa   "DELETE FROM product WHERE code = 'SP000001';"
capsql b10-so-0  "UPDATE sale_order_product SET product_quantity = 0 WHERE product_unit_price = 300000;"
# ---- B11: mức cô lập, lịch sử Flyway, chỉ mục (output EXPLAIN: lab/do-chi-muc.sh) ----
capsql b11-colap  "SHOW transaction_isolation;"
capsql b11-flyway "SELECT version, description FROM flyway_schema_history ORDER BY installed_rank;"
capsql b11-chimuc "SELECT indexname, indexdef FROM pg_indexes WHERE tablename = 'sale_order' AND indexname LIKE 'idx%';"
# ---- B12: năm phần, cổng mở ra ngoài, các tầng ----
capcmd b12-nam-phan "docker compose config --services"
capcmd b12-cong     "grep -nE '\"[^\"]*(3000|3001|9001):[0-9]+\"' docker-compose.yaml"
capcmd b12-tang     "ls $JAVA"
capcmd b12-service  "ls $JAVA/service"
# ---- B15: đọc một controller, đếm bean, cấu hình ----
capcmd b15-controller "grep -nE \"@(RestController|RequestMapping|GetMapping|PostMapping|PatchMapping|DeleteMapping)\" $JAVA/controller/SaleOrderController.java"
capcmd b15-service    "grep -rl \"^@Service\" $JAVA | wc -l"
capcmd b15-tiem       "grep -n \"private final\" $JAVA/service/sale/SaleOrderService.java"
capcmd b15-cauhinh    "grep -nE \"ddl-auto|open-in-view|lock_timeout|swagger-ui\" backend/src/main/resources/application.properties"
# ---- B16: ba địa chỉ mở, thời hạn vé, cookie ----
capcmd b16-mo     "grep -n PUBLIC_PATHS $JAVA/config/SecurityConfig.java"
capcmd b16-han    "grep -n \"Duration.of\" $JAVA/shared/constant/Expiration.java"
capcmd b16-cookie "grep -nE \"httpOnly|sameSite|secure\\(\" $JAVA/service/auth/AuthService.java"
capcmd b16-quyen  "grep -rn \"getManagedShop(\" $JAVA/service --include=*.java -l | sort"
# ---- B17: khoá, transaction, chỗ ghi sổ kho ----
capcmd b17-tx     "grep -rn \"@Transactional\" $JAVA/service | wc -l"
capcmd b17-doc    "grep -rn \"@Transactional(readOnly = true)\" $JAVA/service | wc -l"
capcmd b17-khoa   "grep -rn \"@Lock(\" $JAVA/repository"
capcmd b17-ghi    "grep -rn \"setBalance\\|\\.balance(\" $JAVA --include=*.java"
# ---- B19: số trang, ô tiền dùng ở đâu ----
capcmd b19-trang "find frontend/app -name page.tsx | wc -l"
capcmd b19-tien  "grep -rl \"MoneyField\\|MoneyInput\" frontend/components --include=*.tsx | wc -l"
# ---- B14: bộ kiểm thử, chỗ xử lý lỗi, nhật ký lỗi ghi giao dịch riêng ----
capcmd b14-file  "find backend/src/test -name \"*Test.java\" | sort"
capcmd b14-ca    "grep -n \"DisplayName(\" backend/src/test/java/com/thesis/backend/service/stock/StockServiceTest.java"
capcmd b14-rieng "grep -rn \"REQUIRES_NEW)\" $JAVA/service"
capcmd b14-maloi "grep -n \"static final String\" $JAVA/service/errorlog/ErrorLogService.java"

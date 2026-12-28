#!/bin/bash
# =============================================================================
# lab/do-chi-muc.sh — ĐO XEM CHỈ MỤC GIÚP ĐƯỢC BAO NHIÊU (bài B11)
# -----------------------------------------------------------------------------
# Cách làm: trong MỘT giao dịch, thêm tạm 400 sản phẩm và 40.000 dòng sổ kho, đo câu hỏi "món này còn bao nhiêu",
# xoá chỉ mục, đo lại, rồi ROLLBACK. Nhờ ROLLBACK nên database mẫu "mot_ngay" vẫn y nguyên 8 dòng sổ kho.
# Ghi ra lab/out/b11-*.txt. Số mili giây mỗi máy một khác, cái cần nhìn là phải đọc bao nhiêu dòng.
# Dùng: bash lab/do-chi-muc.sh
# =============================================================================
DIR=$(cd "$(dirname "$0")" && pwd); source "$DIR/moi-truong.sh"
OUT=$DIR/out; TAM=$(mktemp)

# EXPLAIN ANALYZE = chạy thật rồi kể lại database đã đi đường nào. COSTS OFF, TIMING OFF để bớt số cho dễ đọc
TON="EXPLAIN (ANALYZE, COSTS OFF, TIMING OFF) SELECT sum(amount) FROM stock WHERE product_id = (SELECT id FROM product WHERE code = 'THU00200');"
BO="DROP INDEX idx_stock_product_id_created_at;"

$PSQL -d "$DB" -v ON_ERROR_STOP=1 > "$TAM" 2>&1 <<SQL
\echo ==nap
BEGIN;
INSERT INTO product (shop_id, code, name, unit_name, sale_price, cost_price, has_stock)
SELECT (SELECT id FROM shop LIMIT 1), 'THU' || lpad(n::text, 5, '0'), 'Hàng thử số ' || n, 'cái', 10000, 8000, TRUE
FROM generate_series(1, 400) AS n;
INSERT INTO stock (shop_id, product_id, account_id, type, amount, balance)
SELECT p.shop_id, p.id, (SELECT id FROM account LIMIT 1), 4, 1, n
FROM generate_series(1, 100) AS n CROSS JOIN product p WHERE p.code LIKE 'THU%';
ANALYZE stock; ANALYZE product;
\echo ==co
$TON
\echo ==bo
$BO
\echo ==khong
$TON
\echo ==het
ROLLBACK;
SELECT count(*) AS so_dong_so_kho FROM stock;
SQL
lay() { sed -n "/^==$1\$/,/^==/p" "$TAM" | grep -v '^=='; }
{ echo "\$ $TON"; lay co; }     > "$OUT/b11-co-chi-muc.txt"
{ echo "\$ $BO";  lay bo; }     > "$OUT/b11-bo-chi-muc.txt"
{ echo "\$ $TON"; lay khong; }  > "$OUT/b11-khong-chi-muc.txt"
{ echo "\$ ROLLBACK;"; sed -n '/^==het$/,$p' "$TAM" | sed -n '2p'; } > "$OUT/b11-rollback.txt"
lay nap; sed -n '/^==het$/,$p' "$TAM"; rm -f "$TAM"

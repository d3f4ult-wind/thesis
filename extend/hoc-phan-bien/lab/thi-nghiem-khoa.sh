#!/bin/bash
# =============================================================================
# lab/thi-nghiem-khoa.sh — HAI CỬA SỔ psql CHẠY CÙNG LÚC (cho bài B7)
# -----------------------------------------------------------------------------
# Cửa sổ A là "Mẹ đang lưu đơn", giữ khóa dòng ấm. Cửa sổ B là "Tí", gõ các câu người học sẽ gõ.
# Không câu nào ghi dữ liệu, chỉ khóa rồi nhả, nên chạy bao nhiêu lần cũng được.
# =============================================================================
DIR=$(cd "$(dirname "$0")" && pwd); source "$DIR/moi-truong.sh"; OUT=$DIR/out; P="$PSQL -d $DB"
DOC="SELECT name FROM product WHERE code = 'SP000001';"; KHOA="SELECT name FROM product WHERE code = 'SP000001' FOR UPDATE;"
ghi() { { echo "\$ $2"; cat; } > "$OUT/$1.txt"; }
# --- A giữ khóa 5 giây; trong lúc đó B đọc thường, rồi B đòi khóa (chờ tối đa 2 giây) ---
( echo "BEGIN; $KHOA"; sleep 5; echo "COMMIT;" ) | $P >/dev/null 2>&1 &
sleep 0.7
$P -c "$DOC" 2>&1 | ghi b7-doc "$DOC"
$P -c "SET lock_timeout = '2s'" -c "$KHOA" 2>&1 | grep -v "^SET$" | ghi b7-cho "$KHOA"
wait
$P -c "$KHOA" 2>&1 | ghi b7-sau "$KHOA"
# --- Khóa chết: A khóa ấm rồi đòi gạch, B khóa gạch rồi đòi ấm ---
K1="SELECT name FROM product WHERE code = 'SP000001' FOR UPDATE;"; K2="SELECT name FROM product WHERE code = 'SP000002' FOR UPDATE;"
( echo "BEGIN; $K1"; sleep 1.5; echo "$K2 COMMIT;" ) | $P >/tmp/khoa-a.txt 2>&1 &
sleep 0.7
( echo "BEGIN; $K2"; sleep 2; echo "$K1"; sleep 0.2; echo "COMMIT;" ) | $P >/tmp/khoa-b.txt 2>&1
wait
cat /tmp/khoa-a.txt /tmp/khoa-b.txt | grep -A 6 "deadlock" | ghi b7-khoachet "$K1"

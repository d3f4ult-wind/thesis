#!/bin/bash
# =============================================================================
# lab/chup-js.sh — GÕ JAVASCRIPT TỪNG DÒNG BẰNG node (bài B19)
# -----------------------------------------------------------------------------
# Gõ "node" rồi Enter là vào chế độ gõ dòng nào trả kết quả dòng đó. Có thể gõ y như vậy trong thẻ Console của F12.
# Ở đây dùng "node -p" (chạy một dòng rồi in kết quả) cho gọn, kết quả giống hệt.
# Dùng: bash lab/chup-js.sh
# =============================================================================
DIR=$(cd "$(dirname "$0")" && pwd); OUT=$DIR/out
capjs() { { echo "\$ $2"; node -p "$2" 2>&1; } > "$OUT/$1.txt"; cat "$OUT/$1.txt"; }
capjs b19-nhan   "10050 * 1.13"
capjs b19-tronsai "Math.round(10050 * 1.13)"
capjs b19-tron   "Math.round((10050 * Math.round(1.13 * 100)) / 100)"
capjs b19-loc    "'1tr500'.replace(/\\D/g, '')"
capjs b19-bang   "'' == 0"
capjs b19-bangba "'' === 0"
capjs b19-cham   "(1500000).toLocaleString('vi-VN')"

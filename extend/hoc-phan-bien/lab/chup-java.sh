#!/bin/bash
# =============================================================================
# lab/chup-java.sh — GÕ JAVA TỪNG DÒNG BẰNG jshell (bài B18)
# -----------------------------------------------------------------------------
# jshell đi kèm JDK: gõ một dòng Java, máy trả kết quả ngay, không cần tạo class hay biên dịch.
# Script gửi cả danh sách dòng vào MỘT phiên jshell rồi tách kết quả ra từng file, nên số $1, $2… đúng như khi gõ tay.
# Dùng: bash lab/chup-java.sh
# =============================================================================
DIR=$(cd "$(dirname "$0")" && pwd); OUT=$DIR/out
python3 - "$OUT" <<'PY'
import re, subprocess, sys
out = sys.argv[1]
BAI = [
    ("b18-double",   '0.1 + 0.2'),
    ("b18-decimal",  'new BigDecimal("0.1").add(new BigDecimal("0.2"))'),
    ("b18-tron",     'new BigDecimal("333333").multiply(new BigDecimal("0.05")).setScale(0, RoundingMode.HALF_UP)'),
    ("b18-equals",   'new BigDecimal("2.5").equals(new BigDecimal("2.50"))'),
    ("b18-compare",  'new BigDecimal("2.5").compareTo(new BigDecimal("2.50"))'),
    ("b18-tranint",  'Integer.MAX_VALUE + 1'),
    ("b18-stream",   'List.of(300000, 980000, 320000).stream().filter(x -> x > 310000).mapToInt(x -> x).sum()'),
]
nhap = "\n".join(d for _, d in BAI) + "\n/exit\n"
r = subprocess.run(["jshell", "--feedback", "normal"], input=nhap, capture_output=True, text=True).stdout
kq = re.findall(r"^(?:jshell> )*(\$\d+ ==> .*)$", r, re.M)
assert len(kq) == len(BAI), r
for (ten, dong), k in zip(BAI, kq):
    open(f"{out}/{ten}.txt", "w", encoding="utf8").write(f"$ {dong}\n{k}\n")
    print(ten, k)
PY

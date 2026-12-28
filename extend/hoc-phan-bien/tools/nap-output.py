#!/usr/bin/env python3
# =============================================================================
# tools/nap-output.py — CHÈN OUTPUT THẬT CỦA LAB VÀO FILE DỮ LIỆU (src/ → data/)
# -----------------------------------------------------------------------------
# Mục đích:
#   Các file nguồn src/N*.js viết output terminal bằng "chỗ giữ chỗ" thay vì chép tay:
#     "@@n1-ethtool@@"          → toàn bộ output của lab/out/n1-ethtool.txt
#     "@@n2-tcpdump-arp:3,9-10@@" → chỉ lấy dòng 3 và dòng 9 đến 10 (đánh số từ 1,
#                                 KHÔNG tính dòng đầu "$ lệnh" của file)
#   Script thay mỗi chỗ giữ chỗ bằng các dòng THẬT (dạng chuỗi JSON) rồi ghi ra data/.
#   Nhờ vậy output trong app không bao giờ bị gõ sai/bịa khi chép tay.
#
# Ví dụ: python3 tools/nap-output.py          (chạy ở thư mục extend/hoc-phan-bien)
# Lý do: nguyên tắc "KHÔNG BỊA" (xem HUONG-DAN-SUA-BAI.md).
# Lỗi có thể ném: SystemExit nếu thiếu file output hoặc dải dòng vượt quá độ dài file.
# =============================================================================
import json
import os
import re
import sys

GOC = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC, DATA, OUT = (os.path.join(GOC, d) for d in ("src", "data", os.path.join("lab", "out")))
MAU = re.compile(r'"@@([a-z0-9-]+)(?::([0-9,\-]+))?@@"')


def doc_output(ten):
    """Đọc lab/out/<ten>.txt, bỏ dòng đầu "$ lệnh", bỏ dòng trống ở cuối.
    Ví dụ: doc_output("n3-ip-route") → ["default via 10.10.10.1 dev eth0 proto static ", ...]"""
    duong_dan = os.path.join(OUT, ten + ".txt")
    if not os.path.exists(duong_dan):
        sys.exit(f"Thiếu file output: {duong_dan}")
    with open(duong_dan, encoding="utf-8") as f:
        dong = f.read().split("\n")
    if dong and dong[0].startswith("$ "):
        dong = dong[1:]
    while dong and dong[-1].strip() == "":
        dong.pop()
    return [d.rstrip() for d in dong]   # bỏ khoảng trắng thừa cuối dòng (terminal không hiển thị)


def chon_dong(dong, dai):
    """Lọc theo dải "3,9-10" (đánh số từ 1). Không có dải → lấy hết."""
    if not dai:
        return dong
    kq = []
    for phan in dai.split(","):
        a, _, b = phan.partition("-")
        a = int(a); b = int(b) if b else a
        if a < 1 or b > len(dong) or a > b:
            sys.exit(f"Dải dòng {phan} không hợp lệ (file có {len(dong)} dòng)")
        kq.extend(dong[a - 1:b])
    return kq


def thay(m):
    """Thay 1 chỗ giữ chỗ bằng danh sách chuỗi JSON nối bằng dấu phẩy."""
    dong = chon_dong(doc_output(m.group(1)), m.group(2))
    return ", ".join(json.dumps(d, ensure_ascii=False) for d in dong)


def main():
    os.makedirs(DATA, exist_ok=True)
    for ten in sorted(os.listdir(SRC)):
        if not ten.endswith(".js"):
            continue
        with open(os.path.join(SRC, ten), encoding="utf-8") as f:
            noi_dung = f.read()
        moi, so = MAU.subn(thay, noi_dung)
        with open(os.path.join(DATA, ten), "w", encoding="utf-8") as f:
            f.write(moi)
        print(f"{ten}: thay {so} chỗ giữ chỗ")


if __name__ == "__main__":
    main()

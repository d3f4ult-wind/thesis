#!/bin/bash
# =============================================================================
# lab/moi-truong.sh — CẤU HÌNH CHUNG CHO SCRIPT CHỤP OUTPUT
# -----------------------------------------------------------------------------
# Người học KHÔNG cần chạy file này. Nó chỉ cần khi muốn chụp lại output cho mục Terminal (lúc code thay đổi).
#
#   SRC   thư mục gốc dự án (có backend/, frontend/, extend/)
#   DB    database "một ngày ở quán", nạp từ lab/mot-ngay-o-quan.sql
#   PSQL  lệnh psql kèm tham số nối tới PostgreSQL của máy chụp. Trên máy bạn thì là:
#         docker compose exec postgres psql -U thesis
# =============================================================================
SRC=${SRC:-$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)}
DB=${DB:-mot_ngay}
PSQL=${PSQL:-"psql -h 127.0.0.1 -p 5433 -U thesis"}

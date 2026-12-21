#!/usr/bin/env bash
# =====================================================================================
# khoi-phuc.sh – KHÔI PHỤC CSDL QLBH từ một file sao lưu do sao-luu.sh tạo ra (CÁCH 2: cloud)
#
# Hai chế độ:
#   (mặc định) KHÔI PHỤC THỬ – an toàn, KHÔNG đụng vào dữ liệu thật:
#        nạp bản sao lưu vào CSDL tạm "qlbh_khoi_phuc_thu", so số dòng từng bảng với CSDL đang chạy,
#        rồi xoá CSDL tạm. Dùng để kiểm tra định kỳ "bản sao lưu có dùng được không" và để DEMO khi bảo vệ (D03).
#   --that     KHÔI PHỤC THẬT – khi CSDL đang chạy bị hỏng/xoá nhầm:
#        sao lưu trạng thái hiện tại (phòng hối hận) -> dừng app -> xoá và tạo lại CSDL -> nạp bản sao lưu -> bật app.
#
# Cách dùng (đứng trong deploy/cloud/; gọi qua "bash" nên không cần chmod +x):
#   bash khoi-phuc.sh /srv/qlbh-sftp/sao-luu/qlbh_2026-12-20_020000.sql.gz
#   AGE_KEY=~/khoa-sao-luu.txt bash khoi-phuc.sh /srv/qlbh-sftp/sao-luu/qlbh_2026-12-20_020000.sql.gz.age          # file đã mã hoá
#   AGE_KEY=~/khoa-sao-luu.txt bash khoi-phuc.sh /srv/qlbh-sftp/sao-luu/qlbh_2026-12-20_020000.sql.gz.age --that   # khôi phục thật
#
# File .age cần KHOÁ BÍ MẬT (biến AGE_KEY trỏ tới file khoá). Khoá bí mật bình thường KHÔNG nằm trên máy chủ:
# chép tạm lên (scp), dùng xong xoá ngay: shred -u ~/khoa-sao-luu.txt
# =====================================================================================

set -Eeuo pipefail
export PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin

ghi_log() { printf '%s [khoi-phuc] %s\n' "$(date '+%Y-%m-%d %H:%M:%S')" "$*"; }
loi() { ghi_log "LỖI: $*" >&2; exit 1; }

# Lệnh nào lỗi mà không được xử lý riêng (ví dụ mysqldump sai mật khẩu) -> in 1 dòng LỖI rõ ràng rồi thoát.
# trap '...' ERR: chạy đoạn lệnh khi có lệnh lỗi; $LINENO = số dòng lệnh lỗi; trong hàm, $? đầu tiên = mã lỗi.
bao_loi_lenh() { local ma=$?; ghi_log "LỖI: lệnh ở dòng $1 thất bại (mã $ma) - xem thông báo ngay phía trên." >&2; exit "$ma"; }
trap 'bao_loi_lenh $LINENO' ERR

# Giống sao-luu.sh: đọc 1 biến trong .env mà không "source" cả file.
doc_env() {
  local ten="$1" mac_dinh="${2:-}" dong gia_tri
  dong="$(grep -E "^${ten}=" .env | tail -n 1 || true)"
  gia_tri="${dong#*=}"; gia_tri="${gia_tri%$'\r'}"
  gia_tri="${gia_tri%\"}"; gia_tri="${gia_tri#\"}"; gia_tri="${gia_tri%\'}"; gia_tri="${gia_tri#\'}"
  printf '%s' "${gia_tri:-$mac_dinh}"
}

# ---------- Đọc tham số dòng lệnh ----------
# $# = số tham số; $1, $2 = tham số thứ nhất, thứ hai.
if [[ $# -lt 1 ]]; then
  echo "Cách dùng: bash $0 <file .sql.gz hoặc .sql.gz.age> [--that]" >&2
  exit 1
fi
# realpath: đổi đường dẫn tương đối thành tuyệt đối (vì lát nữa script sẽ cd sang thư mục khác).
FILE_SAO_LUU="$(realpath "$1")"
CHE_DO="thu"
if [[ "${2:-}" == "--that" ]]; then CHE_DO="that"; fi
[[ -f "$FILE_SAO_LUU" ]] || loi "không thấy file $FILE_SAO_LUU"

THU_MUC_SCRIPT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$THU_MUC_SCRIPT"
[[ -f .env ]] || loi "không thấy file .env trong $THU_MUC_SCRIPT"
CSDL="$(doc_env MYSQL_DATABASE qlbh)"
CSDL_THU="qlbh_khoi_phuc_thu"

# ---------- Hàm chạy lệnh mysql bằng tài khoản root BÊN TRONG container ----------
# "$@" = toàn bộ tham số truyền vào hàm, giữ nguyên từng tham số (kể cả tham số có dấu cách).
# bash -c '...' _ "$@": chuỗi trong nháy đơn chạy trong container; "_" chiếm vị trí $0, các tham số tiếp theo
# trở thành $1 $2... BÊN TRONG container (nên '"$@"' trong chuỗi nhận đúng tham số của hàm này).
# Mật khẩu root lấy từ biến môi trường MYSQL_ROOT_PASSWORD của container, đưa qua "file ảo" như sao-luu.sh.
mysql_root() {
  docker compose exec -T mysql bash -c \
    'mysql --defaults-extra-file=<(printf "[client]\nuser=root\npassword=%s\n" "$MYSQL_ROOT_PASSWORD") --default-character-set=utf8mb4 "$@"' \
    _ "$@"
}

# ---------- Hàm giải mã (nếu là .age) và giải nén, in nội dung SQL ra đầu ra chuẩn ----------
in_sql() {
  if [[ "$FILE_SAO_LUU" == *.age ]]; then
    [[ -n "${AGE_KEY:-}" && -f "${AGE_KEY:-}" ]] || loi "file đã mã hoá: đặt AGE_KEY=<đường dẫn file khoá bí mật age>"
    # age -d -i <khoá bí mật>: giải mã; gunzip -c: giải nén ra màn hình (đầu ra chuẩn) thay vì ra file.
    age -d -i "$AGE_KEY" "$FILE_SAO_LUU" | gunzip -c
  else
    gunzip -c "$FILE_SAO_LUU"
  fi
}

# ---------- Hàm đếm số dòng mọi bảng của 1 CSDL -> in "tên_bảng<TAB>số_dòng" ----------
# information_schema.tables chỉ cho số dòng ƯỚC LƯỢNG với InnoDB, nên phải COUNT(*) từng bảng cho chính xác.
dem_dong() {
  local db="$1" bang
  # -N: không in tiêu đề cột; -B: in dạng bảng TAB (dễ xử lý bằng lệnh).
  for bang in $(mysql_root -N -B -e "SELECT table_name FROM information_schema.tables WHERE table_schema='$db' AND table_type='BASE TABLE' ORDER BY table_name"); do
    printf '%s\t%s\n' "$bang" "$(mysql_root -N -B -e "SELECT COUNT(*) FROM \`$db\`.\`$bang\`")"
  done
}

ghi_log "File: $FILE_SAO_LUU"

if [[ "$CHE_DO" == "thu" ]]; then
  # ================== KHÔI PHỤC THỬ ==================
  ghi_log "Chế độ THỬ: nạp vào CSDL tạm '$CSDL_THU' (dữ liệu thật '$CSDL' không bị đụng tới)."
  # Đọc thử hết file trước (sai khoá age / file hỏng thì dừng ngay, chưa tạo gì trong MySQL).
  in_sql | tail -n 1 | grep -q '^-- Dump completed' || loi "không đọc được hết bản sao lưu (sai khoá age hoặc file hỏng)."
  # Dù kết thúc thế nào (xong hay lỗi giữa chừng) cũng xoá CSDL tạm. "|| true": lỗi khi dọn dẹp thì bỏ qua.
  trap 'mysql_root -e "DROP DATABASE IF EXISTS \`$CSDL_THU\`;" || true' EXIT
  mysql_root -e "DROP DATABASE IF EXISTS \`$CSDL_THU\`; CREATE DATABASE \`$CSDL_THU\` CHARACTER SET utf8mb4;"
  BAT_DAU=$SECONDS
  in_sql | mysql_root "$CSDL_THU"
  ghi_log "Nạp xong trong $((SECONDS - BAT_DAU)) giây. So sánh số dòng (bản sao lưu | đang chạy):"

  # join -t TAB -a1: ghép 2 danh sách theo tên bảng (cột 1); bảng chỉ có trong bản sao lưu vẫn được in.
  # <(...) = process substitution: dùng kết quả lệnh như một file.
  printf '%-26s %12s %12s\n' "BẢNG" "SAO LƯU" "ĐANG CHẠY"
  # LC_ALL=C: sắp xếp và ghép theo cùng một quy tắc (byte), tránh join báo "file chưa được sắp xếp".
  LC_ALL=C join -t $'\t' -a1 -e '-' -o 0,1.2,2.2 <(dem_dong "$CSDL_THU" | LC_ALL=C sort) <(dem_dong "$CSDL" | LC_ALL=C sort) |
    while IFS=$'\t' read -r bang so_sl so_dc; do
      printf '%-26s %12s %12s\n' "$bang" "$so_sl" "$so_dc"
    done

  # Kiểm tra tối thiểu: phải có bảng lịch sử Flyway và bảng tài khoản -> chứng tỏ đúng là CSDL của QLBH.
  SO_BANG="$(mysql_root -N -B -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='$CSDL_THU' AND table_name IN ('flyway_schema_history','account')")"
  [[ "$SO_BANG" == "2" ]] || loi "bản sao lưu thiếu bảng flyway_schema_history/account – có thể không phải CSDL QLBH (bản refactor)."
  ghi_log "KẾT QUẢ: bản sao lưu ĐỌC ĐƯỢC và nạp được; CSDL tạm sẽ được xoá. (Số dòng chênh lệch nhỏ là bình thường"
  ghi_log "         nếu sau thời điểm sao lưu cửa hàng còn bán/nhập thêm.)"
  exit 0
fi

# ================== KHÔI PHỤC THẬT ==================
ghi_log "Chế độ THẬT: TOÀN BỘ dữ liệu hiện tại của CSDL '$CSDL' sẽ bị THAY bằng nội dung bản sao lưu."
# read -r -p "câu hỏi" bien: hỏi và đọc câu trả lời của người dùng vào biến.
read -r -p "Gõ đúng chữ KHOI PHUC (in hoa) để tiếp tục, gõ khác để huỷ: " XAC_NHAN
[[ "$XAC_NHAN" == "KHOI PHUC" ]] || loi "đã huỷ, không thay đổi gì."

# Chép bản sao lưu được chọn ra một file tạm riêng TRƯỚC khi sao lưu trạng thái hiện tại: dù bước sao lưu bên dưới có
# xoay vòng/xoá file cũ trong thư mục sao lưu thì vẫn khôi phục đúng nội dung đã chọn.
# mktemp: tạo file tạm tên ngẫu nhiên, quyền 600 (chỉ mình đọc); giữ đuôi (.age hoặc .gz) để in_sql nhận đúng loại file.
# trap ... EXIT: kết thúc kiểu gì (xong hay lỗi) cũng xoá file tạm.
BAN_CHEP="$(mktemp --suffix=".${FILE_SAO_LUU##*.}")"
trap 'rm -f "$BAN_CHEP"' EXIT
cp -- "$FILE_SAO_LUU" "$BAN_CHEP"
FILE_SAO_LUU="$BAN_CHEP"

# Trước khi xoá: sao lưu trạng thái hiện tại – nếu khôi phục nhầm bản vẫn quay lại được.
ghi_log "Sao lưu trạng thái hiện tại trước khi khôi phục..."
# Gọi qua "bash" để chạy được kể cả khi file chưa có quyền thực thi (chmod +x).
bash ./sao-luu.sh || loi "không sao lưu được trạng thái hiện tại -> dừng để an toàn."

# Kiểm tra giải mã/giải nén được TRƯỚC khi dừng ứng dụng (sai khoá thì dừng ở đây, cửa hàng vẫn bán được).
in_sql | tail -n 1 | grep -q '^-- Dump completed' || loi "không đọc được hết bản sao lưu (sai khoá age hoặc file hỏng)."

ghi_log "Dừng ứng dụng..."
docker compose stop app
ghi_log "Xoá và tạo lại CSDL '$CSDL', nạp bản sao lưu..."
# Quyền của tài khoản ứng dụng (GRANT trên qlbh.*) vẫn còn sau khi xoá/tạo lại CSDL cùng tên.
mysql_root -e "DROP DATABASE IF EXISTS \`$CSDL\`; CREATE DATABASE \`$CSDL\` CHARACTER SET utf8mb4;"
in_sql | mysql_root "$CSDL"
ghi_log "Bật lại ứng dụng (Flyway kiểm tra lại các migration)..."
docker compose start app
ghi_log "XONG. Xem log: docker compose logs --tail 50 app   – rồi đăng nhập kiểm tra số liệu."

#!/usr/bin/env bash
# =====================================================================================
# sao-luu.sh – SAO LƯU CSDL của ứng dụng QLBH (CÁCH 2: cloud). Cron gọi lúc 2 giờ sáng mỗi đêm.
#
# Script làm 5 bước:
#   1) Đọc cấu hình sao lưu trong file .env (thư mục lưu, số ngày giữ, khoá công khai age).
#   2) Gọi mysqldump BÊN TRONG container mysql -> xuất toàn bộ CSDL ra văn bản SQL.
#      --single-transaction: chụp "ảnh" nhất quán của CSDL mà KHÔNG khoá bảng -> cửa hàng vẫn bán bình thường.
#   3) Nén gzip, kiểm tra file nén không hỏng và có dòng "-- Dump completed" ở cuối (dump chạy hết).
#   4) Nếu có BACKUP_AGE_RECIPIENT: mã hoá bằng age -> file .sql.gz.age (chỉ ai giữ khoá BÍ MẬT mới mở được).
#   5) Chuyển file vào BACKUP_DIR, xoá các bản cũ hơn BACKUP_KEEP_DAYS ngày.
#
# Cách chạy tay (đứng ở bất kỳ đâu):   bash /home/ubuntu/qlbh/deploy/cloud/sao-luu.sh
# Cron (crontab -e của user ubuntu):  0 2 * * * bash /home/ubuntu/qlbh/deploy/cloud/sao-luu.sh >> /home/ubuntu/qlbh-sao-luu.log 2>&1
# (Gọi qua "bash ..." nên chạy được cả khi file chưa có quyền thực thi; muốn gọi ./sao-luu.sh thì chmod +x trước.)
# Người chạy phải dùng được lệnh docker (thuộc nhóm "docker"). Khôi phục: xem khoi-phuc.sh.
# =====================================================================================

# set -E: lệnh "trap ... ERR" có hiệu lực cả trong hàm; -e: gặp lệnh lỗi là DỪNG NGAY (không chạy tiếp với dữ liệu hỏng);
# -u: dùng biến chưa đặt là lỗi (tránh gõ sai tên biến); -o pipefail: trong chuỗi "a | b | c", chỉ cần 1 lệnh lỗi là cả chuỗi lỗi.
set -Eeuo pipefail

# Cron chạy với PATH rất ngắn -> tự đặt PATH đầy đủ để tìm thấy docker, age, gzip, flock.
export PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin

# ---------- Hàm tiện ích ----------
# Hàm in 1 dòng nhật ký có kèm thời gian. "$*" = toàn bộ tham số truyền vào hàm, nối bằng dấu cách.
ghi_log() { printf '%s [sao-luu] %s\n' "$(date '+%Y-%m-%d %H:%M:%S')" "$*"; }

# Hàm báo lỗi rồi thoát với mã 1 (cron/người chạy biết là thất bại). >&2 = in ra luồng lỗi (stderr).
loi() { ghi_log "LỖI: $*" >&2; exit 1; }

# Lệnh nào lỗi mà không được xử lý riêng (ví dụ mysqldump sai mật khẩu) -> in 1 dòng LỖI rõ ràng rồi thoát.
# trap '...' ERR: chạy đoạn lệnh khi có lệnh lỗi; $LINENO = số dòng lệnh lỗi; trong hàm, $? đầu tiên = mã lỗi.
bao_loi_lenh() { local ma=$?; ghi_log "LỖI: lệnh ở dòng $1 thất bại (mã $ma) - xem thông báo ngay phía trên." >&2; exit "$ma"; }
trap 'bao_loi_lenh $LINENO' ERR

# Đọc giá trị 1 biến trong file .env mà KHÔNG "source" cả file (source sẽ CHẠY từng dòng như lệnh bash –
# một giá trị có dấu cách như APP_SHOP_NAME=Tạp hoá A sẽ bị hiểu thành lệnh "hoá").
#   $1 = tên biến, $2 = giá trị mặc định nếu không có. "local" = biến chỉ sống trong hàm.
doc_env() {
  local ten="$1" mac_dinh="${2:-}" dong gia_tri
  # grep -E "^TEN=": tìm dòng bắt đầu bằng TEN=; tail -n 1: nếu khai báo trùng thì lấy dòng cuối (giống Docker Compose).
  # "|| true": grep không thấy thì trả mã lỗi -> thêm || true để set -e không dừng script.
  dong="$(grep -E "^${ten}=" .env | tail -n 1 || true)"
  gia_tri="${dong#*=}"              # ${bien#*=}: cắt bỏ phần từ đầu tới dấu "=" đầu tiên -> còn lại giá trị
  gia_tri="${gia_tri%$'\r'}"        # bỏ ký tự \r nếu file .env bị lưu kiểu Windows (CRLF)
  gia_tri="${gia_tri%\"}"; gia_tri="${gia_tri#\"}"    # bỏ cặp nháy kép bao quanh (nếu có)
  gia_tri="${gia_tri%\'}"; gia_tri="${gia_tri#\'}"    # bỏ cặp nháy đơn bao quanh (nếu có)
  # ${bien:-mac_dinh}: nếu rỗng thì dùng mặc định. printf an toàn hơn echo với chuỗi bất kỳ.
  printf '%s' "${gia_tri:-$mac_dinh}"
}

# ---------- Bước 0: chuẩn bị ----------
# Thư mục chứa chính script này (deploy/cloud/) – cũng là thư mục của docker-compose.yml và .env.
# ${BASH_SOURCE[0]} = đường dẫn file script; dirname lấy phần thư mục; cd + pwd đổi thành đường dẫn tuyệt đối.
THU_MUC_SCRIPT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$THU_MUC_SCRIPT"

# umask 027: file mới tạo có quyền rw-r----- (chủ đọc/ghi, nhóm chỉ đọc, người khác KHÔNG đọc được).
umask 027

[[ -f .env ]] || loi "không thấy file .env trong $THU_MUC_SCRIPT (chép từ .env.example và điền giá trị)."

# ---------- Bước 1: đọc cấu hình ----------
BACKUP_DIR="$(doc_env BACKUP_DIR /srv/qlbh-sftp/sao-luu)"
KEEP_DAYS="$(doc_env BACKUP_KEEP_DAYS 14)"
AGE_RECIPIENT="$(doc_env BACKUP_AGE_RECIPIENT)"

# [[ chuỗi =~ biểu-thức ]]: so khớp regex. ^[0-9]+$ = toàn chữ số.
[[ "$KEEP_DAYS" =~ ^[0-9]+$ ]] || loi "BACKUP_KEEP_DAYS phải là số ngày (đang là: '$KEEP_DAYS')."
if [[ -n "$AGE_RECIPIENT" ]]; then                       # -n: chuỗi KHÔNG rỗng
  [[ "$AGE_RECIPIENT" == age1* ]] || loi "BACKUP_AGE_RECIPIENT phải là khoá công khai age (bắt đầu bằng age1...)."
  # command -v: kiểm tra lệnh có tồn tại không; >/dev/null: bỏ phần in ra.
  command -v age >/dev/null || loi "chưa cài age. Chạy: sudo apt install -y age"
fi
command -v docker >/dev/null || loi "không tìm thấy lệnh docker."

# mkdir -p: tạo thư mục (cả thư mục cha), có rồi thì thôi không báo lỗi.
mkdir -p "$BACKUP_DIR" 2>/dev/null || loi "không tạo được $BACKUP_DIR (xem bước tạo thư mục sao lưu trong HUONG_DAN_CLOUD.md)."
[[ -w "$BACKUP_DIR" ]] || loi "không có quyền ghi vào $BACKUP_DIR."

# Khoá chống chạy chồng (2 bản sao lưu cùng lúc, ví dụ chạy tay đúng lúc cron chạy).
# exec 9>file: mở file khoá ở "ô số 9"; flock -n 9: xin khoá, không được thì thoát ngay (-n = không chờ).
exec 9>"$BACKUP_DIR/.sao-luu.lock"
flock -n 9 || loi "đang có một lần sao lưu khác chạy."

# Thư mục tạm RIÊNG (quyền 700, chỉ user hiện tại đọc được): file chưa mã hoá chỉ nằm ở đây, không lọt vào BACKUP_DIR
# (thư mục mà tài khoản tải sao lưu "saoluu" đọc được).
TAM_DIR="$(mktemp -d)"
# trap ... EXIT: dù script kết thúc bình thường hay lỗi giữa chừng, vẫn xoá thư mục tạm.
trap 'rm -rf "$TAM_DIR"' EXIT

BAT_DAU=$SECONDS                                   # $SECONDS: số giây bash đã chạy -> dùng đo thời gian
# Tên có cả GIÂY: 2 lần sao lưu liền nhau (ví dụ bản an toàn do khoi-phuc.sh --that tạo) không bao giờ trùng tên.
TEN="qlbh_$(date '+%Y-%m-%d_%H%M%S')"              # ví dụ qlbh_2026-12-20_020000
FILE_GZ="$TAM_DIR/$TEN.sql.gz"

# ---------- Bước 2 + 3: dump, nén, kiểm tra ----------
ghi_log "Bắt đầu sao lưu -> $BACKUP_DIR"
# docker compose exec -T mysql ...: chạy lệnh trong container "mysql" đang chạy; -T = không dùng terminal ảo
# (bắt buộc khi đẩy dữ liệu qua ống "|", nếu không dữ liệu nhị phân/xuống dòng bị biến đổi).
# Phần trong nháy đơn '...' được CHẠY BÊN TRONG container, nên $MYSQL_USER, $MYSQL_PASSWORD, $MYSQL_DATABASE là
# biến môi trường CỦA CONTAINER (docker-compose.yml đã truyền vào) – script này không cần biết mật khẩu.
# --defaults-extra-file=<(printf ...): đưa user/mật khẩu cho mysqldump qua một "file ảo" (process substitution)
# thay vì gõ -p<mật khẩu> trên dòng lệnh (dòng lệnh có thể bị người khác xem bằng "ps"; MySQL cũng cảnh báo).
#   --single-transaction : ảnh chụp nhất quán của bảng InnoDB, không khoá bảng.
#   --no-tablespaces     : không cần quyền PROCESS (tài khoản ứng dụng chỉ có quyền trên CSDL qlbh).
#   --hex-blob           : (21/12/2026) ảnh sản phẩm (bảng product_image, kiểu BLOB) ghi dạng số hex 0x... -> file dump
#                          toàn chữ thường, mở / chép bằng công cụ văn bản cũng không hỏng ảnh. Nén xong dung lượng gần như
#                          không đổi (đã thử: 3 ảnh ~0,9 MB -> 1.022.894 byte không hex, 1.021.127 byte có hex).
#   Không dùng --databases -> file không chứa "CREATE DATABASE/USE", nạp được vào CSDL tên bất kỳ (khôi phục thử).
docker compose exec -T mysql bash -c '
  mysqldump --defaults-extra-file=<(printf "[client]\nuser=%s\npassword=%s\n" "$MYSQL_USER" "$MYSQL_PASSWORD") \
            --single-transaction --no-tablespaces --hex-blob --default-character-set=utf8mb4 \
            "$MYSQL_DATABASE"
' | gzip -9 > "$FILE_GZ"

# gzip -t: kiểm tra file nén toàn vẹn. zcat | tail -n 1: dòng cuối của bản dump phải là "-- Dump completed on ..."
# (mysqldump chỉ ghi dòng này khi xuất XONG; thiếu dòng = dump bị ngắt giữa chừng).
gzip -t "$FILE_GZ" || loi "file nén bị hỏng."
DONG_CUOI="$(zcat "$FILE_GZ" | tail -n 1)"
[[ "$DONG_CUOI" == "-- Dump completed"* ]] || loi "bản dump không hoàn chỉnh (dòng cuối: '$DONG_CUOI')."

# ---------- Bước 4: mã hoá (nếu cấu hình) ----------
if [[ -n "$AGE_RECIPIENT" ]]; then
  # age -r <khoá công khai> -o <file ra> <file vào>: mã hoá cho người giữ khoá bí mật tương ứng.
  # Thuật toán của age: X25519 (trao đổi khoá) + ChaCha20-Poly1305 (mã hoá có xác thực – sửa 1 bit là giải mã báo lỗi).
  age -r "$AGE_RECIPIENT" -o "$FILE_GZ.age" "$FILE_GZ"
  FILE_XONG="$FILE_GZ.age"
else
  ghi_log "CẢNH BÁO: chưa đặt BACKUP_AGE_RECIPIENT -> file sao lưu KHÔNG được mã hoá."
  FILE_XONG="$FILE_GZ"
fi

# ---------- Bước 5: chuyển vào thư mục sao lưu, dọn bản cũ ----------
# basename: lấy tên file không kèm thư mục. Chép vào tên ẩn (.xxx.dang-chep) rồi đổi tên: đổi tên trong cùng thư mục
# là thao tác "nguyên tử" -> máy cửa hàng không bao giờ tải phải một file đang chép dở.
TEN_FILE="$(basename "$FILE_XONG")"
# Không bao giờ ghi đè một bản sao lưu đã có (chỉ xảy ra nếu chạy 2 lần trong cùng 1 giây) -> dừng, chạy lại sau.
if [[ -e "$BACKUP_DIR/$TEN_FILE" ]]; then
  loi "đã có file $TEN_FILE trong $BACKUP_DIR - chờ vài giây rồi chạy lại (không ghi đè bản sao lưu cũ)."
fi
cp "$FILE_XONG" "$BACKUP_DIR/.$TEN_FILE.dang-chep"
mv "$BACKUP_DIR/.$TEN_FILE.dang-chep" "$BACKUP_DIR/$TEN_FILE"

# find ... -mtime +N -delete: xoá file sửa đổi lần cuối cách đây hơn N ngày (tính tròn theo 24 giờ).
# -maxdepth 1: chỉ xét ngay trong thư mục, không đi vào thư mục con; -name 'qlbh_*': chỉ xoá file sao lưu.
SO_XOA="$(find "$BACKUP_DIR" -maxdepth 1 -type f -name 'qlbh_*.sql.gz*' -mtime "+$KEEP_DAYS" -print -delete | wc -l)"

# du -h: dung lượng dễ đọc (KB/MB); cut -f1 lấy cột đầu.
KICH_THUOC="$(du -h "$BACKUP_DIR/$TEN_FILE" | cut -f1)"
SO_BAN="$(find "$BACKUP_DIR" -maxdepth 1 -type f -name 'qlbh_*.sql.gz*' | wc -l)"
ghi_log "XONG: $TEN_FILE ($KICH_THUOC) trong $((SECONDS - BAT_DAU)) giây; xoá $SO_XOA bản cũ; hiện giữ $SO_BAN bản."

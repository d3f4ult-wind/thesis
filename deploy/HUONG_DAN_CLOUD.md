# CÁCH 2 – Triển khai lên máy chủ cloud (Oracle Cloud Always Free) – bản refactor `E:\thesis`

> Đọc `deploy/README.md` trước để biết vì sao chọn cách này. Hướng dẫn viết cho người **chưa từng thuê VPS**:
> mỗi bước có lệnh để chép, giải thích ngắn và **cách kiểm tra** đã làm đúng chưa.
> Kiến trúc: 1 máy ảo Ubuntu chạy Docker Compose gồm 3 container (`mysql`, `app`, `caddy`) – đúng D02/D03 (`design/decisions.md`).

```
Điện thoại (4G/Wi-Fi) ──HTTPS 443──▶ [caddy] ──HTTP nội bộ──▶ [app :8080] ──JDBC nội bộ──▶ [mysql :3306]
                                       │ tự xin chứng chỉ        Spring Boot 4        (mạng "backend" kín,
                                       │ Let's Encrypt           + frontend/           không ra Internet)
Máy quán (Windows) ◀──SFTP chỉ đọc── /srv/qlbh-sftp/sao-luu  ◀── sao-luu.sh (cron 2h sáng, mã hoá age)
```

**Thời gian:** lần đầu khoảng 2–3 giờ (phần lâu nhất là đăng ký tài khoản Oracle).
**Chi phí:** 0đ nếu nằm trong hạn mức Always Free. Tên miền DuckDNS miễn phí.

**Khác bản viết cho code gốc** (`E:\DoAnTotNghiepWeb\deploy`): build từ `backend/` + `frontend/` (Java 25), biến môi trường
`MYSQL_*`/`JWT_SECRET`/`APP_ADMIN_*`, đăng nhập bằng **số điện thoại**, bảng tài khoản là `account`, Swagger và in câu SQL bị tắt khi chạy thật.

---

## Mục lục
0. [Chuẩn bị trên máy dev](#0-chuẩn-bị-trên-máy-dev)
1. [Đăng ký Oracle Cloud Free Tier](#1-đăng-ký-oracle-cloud-free-tier)
2. [Tạo máy ảo](#2-tạo-máy-ảo-ampere-a1)
3. [Mở cổng 80/443](#3-mở-cổng-80443-2-lớp)
4. [Cài đặt trong máy ảo](#4-cài-đặt-trong-máy-ảo)
5. [Tên miền miễn phí DuckDNS](#5-tên-miền-miễn-phí-duckdns)
6. [Đưa code lên và chạy](#6-đưa-code-lên-và-chạy)
7. [Đăng nhập lần đầu](#7-đăng-nhập-lần-đầu-và-bàn-giao-tài-khoản)
8. [Sao lưu hằng đêm + khôi phục thử](#8-sao-lưu-hằng-đêm--khôi-phục-thử)
9. [Bản sao về máy tính ở quán](#9-bản-sao-về-máy-tính-ở-quán-d03)
10. [Giám sát](#10-giám-sát)
11. [Cập nhật phiên bản mới](#11-cập-nhật-phiên-bản-mới)
12. [Lệnh vận hành hay dùng](#12-lệnh-vận-hành-hay-dùng)
13. [Xử lý sự cố](#13-xử-lý-sự-cố)
14. [Rủi ro của gói miễn phí và phương án dự phòng](#14-rủi-ro-của-gói-miễn-phí-và-phương-án-dự-phòng)

---

## 0. Chuẩn bị trên máy dev

1. **Chạy test** (PowerShell, trong `E:\thesis\backend`, cần MySQL của máy dev đang chạy như mọi lần):
   `.\mvnw.cmd test` → phải `BUILD SUCCESS`, dòng `Tests run: ...` có `Failures: 0, Errors: 0`.
   Docker trên máy chủ build với `-DskipTests` nên test phải chạy ở đây.
2. **Commit** các thư mục `backend\`, `frontend\`, `deploy\` (mọi thay đổi muốn đưa lên). Lệnh đóng gói ở bước 6 chỉ lấy file **đã commit**
   – nhờ vậy `backend\.env` (đã nằm trong `.gitignore`) **không bao giờ** bị gửi lên máy chủ.
3. Chuẩn bị: email, số điện thoại nhận SMS, **thẻ thanh toán quốc tế** (Visa/Mastercard) để Oracle xác minh danh tính.
4. Một **trình quản lý mật khẩu** (Bitwarden, KeePass…) hoặc sổ cất kỹ để lưu: mật khẩu Oracle, file `.env`, khoá SSH, khoá age.
   **Mất file `.env` = mất mật khẩu root MySQL và khoá JWT.**

## 1. Đăng ký Oracle Cloud Free Tier

1. Vào trang đăng ký Free Tier của Oracle Cloud, điền thông tin, xác minh email + SMS + thẻ.
2. **Chọn Home Region thật kỹ – không đổi được về sau.** Máy ảo Always Free chỉ tạo được ở Home Region.
   Gần Việt Nam nhất là **Singapore** (độ trễ thấp).
3. Đăng nhập Console. Nếu bị từ chối thẻ/đăng ký không qua: chuyển sang VPS trả phí (mục 14) hoặc Cách 1 – các file trong `deploy/cloud/`
   dùng y nguyên cho mọi VPS Ubuntu.

> Hạn mức Always Free hiện tại (tài liệu Oracle, đọc 19/12/2026): Ampere A1 1.500 OCPU-giờ + 9.000 GB-giờ/tháng
> (≈ **2 OCPU + 12 GB RAM** chạy cả tháng), 200 GB Block Volume + 5 bản backup volume, 10 TB dữ liệu ra/tháng.
> Hạn mức này **đã từng bị giảm** (trước đây là 4 OCPU/24 GB) – nên kiểm tra lại trang Always Free Resources trước khi làm.

## 2. Tạo máy ảo (Ampere A1)

**2.1. Tạo khoá SSH trên máy Windows** (PowerShell thường, không cần admin):

```powershell
ssh-keygen -t ed25519 -f $HOME\.ssh\oracle_qlbh -C "qlbh-oracle"
# Khi hỏi passphrase: nên đặt (máy dùng chung) hoặc nhấn Enter 2 lần để bỏ trống
Get-Content $HOME\.ssh\oracle_qlbh.pub     # khoá CÔNG KHAI – lát dán vào Oracle
```
Khoá **bí mật** `oracle_qlbh` (không đuôi) không bao giờ gửi cho ai.

**2.2. Tạo mạng (VCN):** Console → Networking → Virtual cloud networks → **Start VCN Wizard** →
*Create VCN with Internet Connectivity* → đặt tên `qlbh-vcn` → Next → Create.

**2.3. Tạo máy ảo:** Console → Compute → Instances → **Create instance**:

| Mục | Chọn |
|---|---|
| Name | `qlbh` |
| Image | **Canonical Ubuntu 24.04** (bản dành cho Ampere/aarch64 – Console tự chọn khi đổi shape) |
| Shape | Change shape → **Ampere** → `VM.Standard.A1.Flex` → **1 OCPU, 6 GB RAM** (xem lý do ở mục 14) |
| Networking | VCN `qlbh-vcn`, **public subnet**, *Assign a public IPv4 address* = Yes |
| SSH keys | *Paste public keys* → dán nội dung `oracle_qlbh.pub` |
| Boot volume | để mặc định (~47–50 GB) |

Bấm **Create**, chờ trạng thái **Running**, chép **Public IP address**.
Gặp lỗi *Out of host capacity*: Oracle đang hết máy A1 ở vùng đó – thử Availability Domain khác hoặc thử lại sau (tài liệu Oracle hướng dẫn đúng như vậy).

**2.4. Đăng nhập thử** (PowerShell):
```powershell
ssh -i $HOME\.ssh\oracle_qlbh ubuntu@<PUBLIC_IP>
```
Lần đầu gõ `yes` để chấp nhận dấu vân tay máy chủ. Thấy dấu nhắc `ubuntu@qlbh:~$` là thành công.
Ảnh Ubuntu của Oracle **chỉ cho đăng nhập bằng khoá**, không bằng mật khẩu – an toàn trước dò mật khẩu.

## 3. Mở cổng 80/443 (2 lớp)

Mặc định chỉ cổng 22 (SSH) vào được. Phải mở ở **cả 2 lớp**:

**3.1. Lớp cloud – Security List:** Instance → Subnet → Security → Default Security List → **Add Ingress Rules**:

| Source CIDR | IP Protocol | Destination Port | Ghi chú |
|---|---|---|---|
| `0.0.0.0/0` | TCP | `80` | Caddy xác minh tên miền + chuyển http→https |
| `0.0.0.0/0` | TCP | `443` | HTTPS |
| `0.0.0.0/0` | UDP | `443` | HTTP/3 (tuỳ chọn) |

**Không** mở 3306 hay 8080.

**3.2. Lớp trong máy – iptables** (làm **trước** khi cài Docker). Ảnh Ubuntu của Oracle có sẵn luật chặn mọi cổng trừ 22:
```bash
sudo iptables -L INPUT -n --line-numbers
# Tìm dòng "REJECT ... reject-with icmp-host-prohibited" (thường là số 6). Chèn luật mới TRƯỚC dòng đó:
sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 80 -j ACCEPT
sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 443 -j ACCEPT
sudo iptables -I INPUT 6 -m state --state NEW -p udp --dport 443 -j ACCEPT
sudo netfilter-persistent save        # lưu để còn hiệu lực sau khi khởi động lại
sudo iptables -L INPUT -n --line-numbers   # kiểm tra: 3 dòng ACCEPT 80/443 nằm TRÊN dòng REJECT
```
Không dùng `ufw` trên ảnh này (xung đột với luật iptables có sẵn của Oracle).

## 4. Cài đặt trong máy ảo

```bash
# 4.1. Cập nhật hệ điều hành + múi giờ Việt Nam (để cron 2 giờ sáng là 2 giờ sáng giờ VN)
sudo apt update && sudo apt -y upgrade
sudo timedatectl set-timezone Asia/Ho_Chi_Minh
sudo apt install -y age          # công cụ mã hoá file sao lưu
sudo reboot                      # nếu upgrade có cập nhật kernel; chờ 1 phút rồi ssh lại
```

```bash
# 4.2. Cài Docker Engine từ kho chính thức của Docker (theo docs.docker.com/engine/install/ubuntu)
sudo apt install -y ca-certificates curl
sudo install -m 0755 -d /etc/apt/keyrings
sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
sudo chmod a+r /etc/apt/keyrings/docker.asc
sudo tee /etc/apt/sources.list.d/docker.sources <<EOF
Types: deb
URIs: https://download.docker.com/linux/ubuntu
Suites: $(. /etc/os-release && echo "${UBUNTU_CODENAME:-$VERSION_CODENAME}")
Components: stable
Architectures: $(dpkg --print-architecture)
Signed-By: /etc/apt/keyrings/docker.asc
EOF
sudo apt update
sudo apt install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin

# Cho user ubuntu dùng docker không cần sudo (nhóm docker có quyền tương đương root – chỉ thêm user tin cậy)
sudo usermod -aG docker ubuntu
exit        # THOÁT ssh rồi đăng nhập lại để nhóm mới có hiệu lực
```
Kiểm tra sau khi đăng nhập lại: `docker run --rm hello-world` → in *Hello from Docker!*; `docker compose version`.

**4.3. Cập nhật bảo mật tự động:** ảnh Ubuntu cloud bật sẵn `unattended-upgrades` (tự cài bản vá bảo mật hằng ngày).
Kiểm tra: `systemctl status unattended-upgrades` → *active*. Nên `sudo reboot` mỗi tháng một lần vào giờ quán đóng cửa
(file `/var/run/reboot-required` xuất hiện nghĩa là cần khởi động lại). Lưu ý: khởi động lại = **mọi người phải đăng nhập lại**
(phiên đăng nhập 7 ngày của bản refactor lưu trong bộ nhớ ứng dụng).

## 5. Tên miền miễn phí DuckDNS

1. Vào trang DuckDNS, đăng nhập (Google/GitHub…), tạo sub domain, ví dụ `tenquan` → được `tenquan.duckdns.org`.
2. Ô *current ip*: điền **Public IP** của máy ảo → *update ip*.
3. Kiểm tra (PowerShell trên máy dev): `Resolve-DnsName tenquan.duckdns.org` → ra đúng IP máy ảo.
4. (Tuỳ chọn) Nếu IP máy ảo có thể đổi, cho máy ảo tự cập nhật 5 phút/lần: `crontab -e` rồi thêm
   (thay `TEN` và `TOKEN` lấy ở trang DuckDNS; token là bí mật):
   ```
   */5 * * * * curl -fsS "https://www.duckdns.org/update?domains=TEN&token=TOKEN&ip=" >/dev/null 2>&1
   ```

Muốn tên miền đẹp/lâu dài (khuyến nghị khi bàn giao thật): mua tên miền riêng, tạo bản ghi **A** trỏ về IP máy ảo – các bước sau giữ nguyên.

## 6. Đưa code lên và chạy

**6.1. Đóng gói trên máy dev** (PowerShell, trong `E:\thesis`):
```powershell
git archive --format=tar.gz -o $env:TEMP\qlbh.tar.gz HEAD backend frontend deploy
scp -i $HOME\.ssh\oracle_qlbh $env:TEMP\qlbh.tar.gz ubuntu@<PUBLIC_IP>:~/
```
`git archive` chỉ lấy file **đã commit**: không có `backend\target\`, không có `backend\.env` (bí mật của máy dev) – đúng thứ đã test.
Chưa muốn commit? Thay dòng đầu bằng (bắt buộc giữ 2 chỗ `--exclude`):
`tar -czf $env:TEMP\qlbh.tar.gz --exclude=backend/target --exclude=backend/.env backend frontend deploy`

**6.2. Giải nén trên máy ảo:**
```bash
mkdir -p ~/qlbh && tar -xzf ~/qlbh.tar.gz -C ~/qlbh
cd ~/qlbh/deploy/cloud && ls -a     # thấy Dockerfile, docker-compose.yml, Caddyfile, .env.example, *.sh
ls ~/qlbh/backend/.env 2>/dev/null && echo "CẢNH BÁO: có backend/.env – xoá đi" || echo "OK: không có bí mật máy dev"
```

**6.3. Tạo file `.env`:**
```bash
cp .env.example .env && chmod 600 .env
# Tự sinh 3 bí mật máy dùng (không cần nhớ, nhưng NÊN lưu bản sao file .env vào trình quản lý mật khẩu):
sed -i "s/^MYSQL_ROOT_PASSWORD=$/MYSQL_ROOT_PASSWORD=$(openssl rand -hex 24)/; s/^MYSQL_PASSWORD=$/MYSQL_PASSWORD=$(openssl rand -hex 24)/; s/^JWT_SECRET=$/JWT_SECRET=$(openssl rand -hex 32)/" .env
nano .env     # sửa DOMAIN=tenquan.duckdns.org ; APP_ADMIN_PHONE (9–11 chữ số) ; APP_ADMIN_PASSWORD (12–40 ký tự) ; APP_SHOP_* nếu có
              # (APP_SHOP_NAME, _ADDRESS, _PHONE, _DESCRIPTION được in ở đầu hoá đơn bán hàng – thêm 21/12/2026)
```
Kiểm tra: `docker compose config --quiet && echo OK` → in `OK` (thiếu biến bắt buộc thì báo *required variable … is missing a value*,
kèm câu tiếng Việt "Chưa đặt … trong file .env"). Kiểm tra độ dài khoá JWT: `grep -c '^JWT_SECRET=.\{64\}$' .env` → in `1`.

**6.4. Chạy:**
```bash
docker compose up -d --build      # lần đầu 5–10 phút: tải image, tải thư viện Maven, build jar
docker compose ps                 # mysql: "healthy"; app, caddy: "running"/"Up"
docker compose logs -f app        # chờ "Started BackendApplication" và "Đã tạo tài khoản ADMIN '…'" – Ctrl+C để thoát xem
docker compose logs caddy | grep -i "certificate obtained"   # Caddy đã có chứng chỉ HTTPS
```

**6.5. Kiểm tra từ bên ngoài** (điện thoại dùng 4G, tắt Wi-Fi): mở `https://tenquan.duckdns.org` → tự chuyển tới trang đăng nhập, có ổ khoá.
Kiểm tra bảo mật nhanh trên máy ảo:
```bash
D=tenquan.duckdns.org
curl -sI https://$D/login.html | grep -i -E "strict-transport|x-frame|x-content-type"     # có 3 header bảo mật
for p in swagger-ui.html v3/api-docs; do printf '%s -> ' $p; curl -s -o /dev/null -w '%{http_code}\n' https://$D/$p; done   # cả 2 phải 404
curl -s -o /dev/null -w 'manifest -> %{http_code}\n' https://$D/assets/manifest.json   # 200: điện thoại cài được "app"
sudo ss -tlnp | grep -E ':3306|:8080' || echo "OK: 3306/8080 không mở ra ngoài"
docker compose exec app ls -a /app      # chỉ thấy app.jar và frontend – KHÔNG có .env (bí mật máy dev không vào image)
```

## 7. Đăng nhập lần đầu và bàn giao tài khoản

1. Đăng nhập bằng **số điện thoại** `APP_ADMIN_PHONE` + `APP_ADMIN_PASSWORD` → menu tài khoản → **Đổi mật khẩu** ngay.
2. ADMIN tạo tài khoản cho bố, mẹ, con gái (CHỦ) và nhân viên (nếu có): mỗi người đăng nhập bằng **SĐT của mình**, **mật khẩu riêng ≥ 12 ký tự**
   (ứng dụng chặn dưới 8 ký tự và các mật khẩu dễ đoán – quy định khi bàn giao nên chặt hơn) + **PIN riêng** (dùng khi đổi người trên cùng máy).
3. Xoá giá trị `APP_ADMIN_PASSWORD` trong `.env` (để trống) – không còn dùng tới: `nano .env` rồi `docker compose up -d`
   (tạo lại container app với cấu hình mới; dữ liệu nằm trong volume MySQL nên không mất).
4. CSDL thật **trống** (không bật profile `demo`): nhập danh mục, nhà cung cấp, sản phẩm, tồn đầu kỳ.
5. Cài "app" lên điện thoại từng người: `HUONG_DAN_APP_VA_TU_XA.md` mục 6.

## 8. Sao lưu hằng đêm + khôi phục thử

**8.1. Tạo cặp khoá age – trên MÁY QUÁN (Windows), không phải máy chủ:**
tải bản `age-…-windows-amd64.zip` từ trang phát hành chính thức của age, giải nén vào `C:\QLBH\sao-luu\age\`, rồi:
```powershell
New-Item -ItemType Directory -Force C:\QLBH-SaoLuu-Cloud | Out-Null
C:\QLBH\sao-luu\age\age-keygen.exe -o C:\QLBH-SaoLuu-Cloud\khoa-bi-mat-age.txt
# Dòng in ra "Public key: age1...." là KHOÁ CÔNG KHAI -> chép lại
```
- **Khoá bí mật** (`khoa-bi-mat-age.txt`, dòng `AGE-SECRET-KEY-1…`): cất **2 nơi** (máy quán + USB/giấy để trong tủ). **Mất khoá = mọi bản sao lưu mã hoá trở thành vô dụng.**
- Máy chủ chỉ giữ khoá **công khai** → kẻ chiếm được máy chủ cũng không đọc được các bản sao lưu cũ đã chép đi nơi khác.

**8.2. Thư mục sao lưu + tài khoản chỉ-đọc trên máy chủ** (thư mục này dùng cho cả mục 9):
```bash
sudo mkdir -p /srv/qlbh-sftp/sao-luu
sudo useradd --system --user-group --no-create-home --home-dir /srv/qlbh-sftp --shell /usr/sbin/nologin saoluu
sudo chown root:root /srv/qlbh-sftp && sudo chmod 755 /srv/qlbh-sftp          # bắt buộc của SFTP chroot
sudo chown ubuntu:saoluu /srv/qlbh-sftp/sao-luu && sudo chmod 2750 /srv/qlbh-sftp/sao-luu
# 2750: ubuntu ghi; nhóm saoluu chỉ đọc; người khác không vào được; số 2 (setgid) = file mới tự thuộc nhóm saoluu
```

**8.3. Khai báo trong `.env`** (`nano ~/qlbh/deploy/cloud/.env`): `BACKUP_AGE_RECIPIENT=age1....` (khoá công khai ở 8.1).
`BACKUP_DIR=/srv/qlbh-sftp/sao-luu` và `BACKUP_KEEP_DAYS=14` để mặc định.

**8.4. Chạy thử + lập lịch:**
```bash
bash ~/qlbh/deploy/cloud/sao-luu.sh
ls -lh /srv/qlbh-sftp/sao-luu/       # thấy qlbh_YYYY-MM-DD_HHMMSS.sql.gz.age
crontab -e                           # chọn nano, thêm dòng dưới vào cuối, lưu
```
```
0 2 * * * bash /home/ubuntu/qlbh/deploy/cloud/sao-luu.sh >> /home/ubuntu/qlbh-sao-luu.log 2>&1
```
Sáng hôm sau kiểm tra: `tail -3 ~/qlbh-sao-luu.log` → dòng `XONG: ...`.

**8.5. Khôi phục THỬ (làm ngay lần đầu, rồi mỗi tháng 1 lần; dùng để demo D03 khi bảo vệ):**
khoá bí mật không nằm trên máy chủ nên chép tạm lên, dùng xong xoá hẳn:
```powershell
scp -i $HOME\.ssh\oracle_qlbh C:\QLBH-SaoLuu-Cloud\khoa-bi-mat-age.txt ubuntu@<PUBLIC_IP>:~/
```
```bash
cd ~/qlbh/deploy/cloud
AGE_KEY=~/khoa-bi-mat-age.txt bash khoi-phuc.sh /srv/qlbh-sftp/sao-luu/qlbh_<ngày-giờ>.sql.gz.age
shred -u ~/khoa-bi-mat-age.txt      # xoá hẳn khoá bí mật khỏi máy chủ
```
Kết quả: bảng so sánh số dòng từng bảng (bản sao lưu | đang chạy) và dòng `KẾT QUẢ: bản sao lưu ĐỌC ĐƯỢC và nạp được`.
Chế độ thử nạp vào CSDL tạm `qlbh_khoi_phuc_thu` rồi xoá – **không đụng dữ liệu thật**; script kiểm tra bản sao lưu có bảng
`flyway_schema_history` và `account` (đúng CSDL của bản refactor).

**8.6. Khôi phục THẬT** (chỉ khi dữ liệu thật hỏng/xoá nhầm): như 8.5 nhưng thêm `--that` ở cuối lệnh.
Script hỏi xác nhận (gõ `KHOI PHUC`), **tự sao lưu trạng thái hiện tại trước**, dừng app, thay CSDL, bật lại app.

**8.7. Thêm 1 lớp (tuỳ chọn):** Console → Block Storage → Boot Volumes → chụp *backup* thủ công trước mỗi lần nâng cấp lớn
(Always Free có 5 bản backup volume).

## 9. Bản sao về máy tính ở quán (D03)

Mục tiêu: mỗi ngày máy quán tự tải các file sao lưu (đã mã hoá) về – phòng trường hợp mất cả máy chủ/tài khoản cloud.
Máy quán đăng nhập bằng tài khoản `saoluu`: **chỉ SFTP, chỉ đọc, bị nhốt trong `/srv/qlbh-sftp`** (đã kiểm tra:
không mở được shell, không ghi/xoá được file, không xem được thư mục khác).

**9.1. Tạo khoá SSH riêng trên máy quán** (PowerShell của user sẽ chạy tác vụ):
```powershell
ssh-keygen -t ed25519 -C "may-quan-qlbh" -f $HOME\.ssh\qlbh_saoluu
# Khi hỏi passphrase: nhấn Enter 2 lần (để TRỐNG – tác vụ chạy tự động không có ai gõ passphrase)
Get-Content $HOME\.ssh\qlbh_saoluu.pub
```
Để trống passphrase chấp nhận được vì khoá này chỉ mở được tài khoản chỉ-đọc ở trên và chỉ đọc được file đã mã hoá.

**9.2. Khai báo khoá + giới hạn tài khoản trên máy chủ:**
```bash
sudo mkdir -p /etc/ssh/authorized_keys && sudo chmod 755 /etc/ssh/authorized_keys
sudo nano /etc/ssh/authorized_keys/saoluu          # dán 1 dòng khoá công khai từ 9.1, lưu
sudo chmod 644 /etc/ssh/authorized_keys/saoluu
sudo cp /etc/ssh/sshd_config /etc/ssh/sshd_config.truoc-qlbh     # bản lưu để quay lại nếu sai
sudo tee -a /etc/ssh/sshd_config <<'EOF'

# ---- QLBH: tài khoản "saoluu" chỉ được TẢI file sao lưu (SFTP chỉ đọc, bị nhốt trong /srv/qlbh-sftp) ----
Match User saoluu
    ChrootDirectory /srv/qlbh-sftp
    ForceCommand internal-sftp -R
    AuthorizedKeysFile /etc/ssh/authorized_keys/%u
    AllowTcpForwarding no
    X11Forwarding no
    PermitTTY no
EOF
sudo sshd -t && echo "Cấu hình SSH hợp lệ"       # BẮT BUỘC thấy dòng này rồi mới làm tiếp
sudo systemctl restart ssh
```
**An toàn:** giữ nguyên cửa sổ SSH đang mở; mở cửa sổ PowerShell MỚI thử `ssh -i $HOME\.ssh\oracle_qlbh ubuntu@<IP>`.
Vào được mới đóng cửa sổ cũ. Lỡ sai: dùng cửa sổ cũ chạy `sudo cp /etc/ssh/sshd_config.truoc-qlbh /etc/ssh/sshd_config && sudo systemctl restart ssh`.
(Khối `Match` đặt ở **cuối** file `sshd_config` vì mọi dòng sau `Match` chỉ áp dụng cho user đó.)

**9.3. Kết nối tay lần đầu từ máy quán** (để chấp nhận dấu vân tay máy chủ):
```powershell
sftp -i $HOME\.ssh\qlbh_saoluu saoluu@tenquan.duckdns.org
# gõ yes ; rồi tại dấu nhắc sftp>:  ls /sao-luu   (thấy file qlbh_...)  ;  bye
```

**9.4. Tác vụ hằng ngày:** chép `deploy\cloud\tai-sao-luu-ve-pc.ps1` vào `C:\QLBH-SaoLuu-Cloud\`, sửa `$MayChu` trong `param(...)`
(hoặc truyền `-MayChu` khi chạy), chạy tay 1 lần:
```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File C:\QLBH-SaoLuu-Cloud\tai-sao-luu-ve-pc.ps1
```
Thấy `OK: bản mới nhất qlbh_... (x giờ trước)` thì lập lịch (PowerShell, user đang đăng nhập máy quán):
```powershell
$a = New-ScheduledTaskAction -Execute "powershell.exe" -Argument '-NoProfile -ExecutionPolicy Bypass -File "C:\QLBH-SaoLuu-Cloud\tai-sao-luu-ve-pc.ps1"'
$t = New-ScheduledTaskTrigger -Daily -At 8:00am
$s = New-ScheduledTaskSettingsSet -StartWhenAvailable -RunOnlyIfNetworkAvailable
Register-ScheduledTask -TaskName "QLBH - Tai sao luu tu cloud" -Action $a -Trigger $t -Settings $s
```
`-StartWhenAvailable`: lỡ giờ (máy tắt lúc 8h) thì chạy ngay khi máy bật. Nhật ký: `C:\QLBH-SaoLuu-Cloud\nhat-ky-tai-sao-luu.txt`
– dòng **CẢNH BÁO** nghĩa là sao lưu trên máy chủ đã ngừng hơn 36 giờ.

## 10. Giám sát

- **Website sống hay chết:** UptimeRobot gói Free (dùng được cho mục đích thương mại theo điều khoản hiện tại) →
  thêm monitor HTTP(s) `https://tenquan.duckdns.org/login.html` → nhận email khi sập.
- **Hằng tuần (5 phút):** `tail -3 ~/qlbh-sao-luu.log` · `df -h /` (ổ còn trống) · `docker compose ps` ·
  trang **Nhật ký lỗi** của ADMIN trong ứng dụng.
- **Email từ Oracle** về "idle instance" hoặc thay đổi chính sách: xem mục 14.

## 11. Cập nhật phiên bản mới

```powershell
# Máy dev: test -> commit -> đóng gói -> gửi lên
cd E:\thesis\backend ; .\mvnw.cmd test ; cd ..
git archive --format=tar.gz -o $env:TEMP\qlbh.tar.gz HEAD backend frontend deploy
scp -i $HOME\.ssh\oracle_qlbh $env:TEMP\qlbh.tar.gz ubuntu@<PUBLIC_IP>:~/
```
```bash
# Máy chủ: sao lưu TRƯỚC -> ghi đè code (file .env không bị đụng tới) -> build lại
bash ~/qlbh/deploy/cloud/sao-luu.sh
cp ~/qlbh.tar.gz ~/qlbh-$(date +%F).tar.gz          # giữ bản để quay lui
tar -xzf ~/qlbh.tar.gz -C ~/qlbh
cd ~/qlbh/deploy/cloud && docker compose up -d --build
docker compose logs -f app                           # Flyway tự chạy các migration mới
docker image prune -f                                # dọn image cũ không dùng
```
Giao diện (`frontend/`) nằm trong image nên cập nhật cùng lúc. Sau khi cập nhật, mọi người **tải lại trang** (vuốt xuống trên điện thoại)
để nhận file JS/CSS mới.
Quay lui: giải nén lại bản `qlbh-<ngày>.tar.gz` cũ rồi `docker compose up -d --build`. Nếu bản mới đã chạy migration
thay đổi bảng thì phải khôi phục cả CSDL từ bản sao lưu vừa tạo (mục 8.6) – Flyway không tự "lùi" migration.
**Không bao giờ sửa file migration đã chạy** (các file `V000x` có sẵn): Flyway so checksum và sẽ từ chối khởi động.

## 12. Lệnh vận hành hay dùng

| Việc | Lệnh (trong `~/qlbh/deploy/cloud`) |
|---|---|
| Trạng thái | `docker compose ps` |
| Log ứng dụng (50 dòng cuối / theo dõi) | `docker compose logs --tail 50 app` / `docker compose logs -f app` |
| Khởi động lại ứng dụng (mọi người phải đăng nhập lại) | `docker compose restart app` |
| Dừng / chạy lại cả hệ thống | `docker compose stop` / `docker compose up -d` |
| Vào MySQL (gõ mật khẩu root trong `.env`) | `docker compose exec mysql mysql -uroot -p qlbh` |
| Dung lượng Docker | `docker system df` |
| **KHÔNG BAO GIỜ** (xoá luôn dữ liệu) | ~~`docker compose down -v`~~ |

## 13. Xử lý sự cố

| Hiện tượng | Nguyên nhân thường gặp → cách xử lý |
|---|---|
| Caddy không lấy được chứng chỉ (`docker compose logs caddy` báo lỗi ACME/timeout) | DNS chưa trỏ đúng IP (mục 5) · cổng 80 bị chặn ở Security List hoặc iptables (mục 3) · gõ sai `DOMAIN` trong `.env` |
| `app` khởi động lại liên tục | `docker compose logs app`: sai `MYSQL_PASSWORD` (đã đổi `.env` SAU lần chạy đầu – biến MySQL chỉ có tác dụng lần đầu) · `IllegalStateException` = CSDL còn trống mà thiếu `APP_ADMIN_PHONE`/`APP_ADMIN_PASSWORD` |
| Đăng nhập báo lỗi hệ thống (mã E-…) ngay lần đầu | `docker compose logs app \| grep -i WeakKey`: `JWT_SECRET` ngắn hơn 32 ký tự → tạo lại bằng `openssl rand -hex 32` rồi `docker compose up -d` |
| Trang trắng / 404 ở mọi trang HTML | Image thiếu giao diện: `docker compose exec app ls /app/frontend` phải thấy `index.html`. Nếu trống → build context sai (phải giải nén đủ `frontend/` cạnh `backend/`) |
| Báo *Public Key Retrieval is not allowed* | Kết nối JDBC không dùng được TLS. Thêm vào khóa `command:` của app: `--spring.datasource.url=jdbc:mysql://mysql:3306/qlbh?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true` (chấp nhận được vì kết nối nằm trong mạng nội bộ Docker) |
| Cứ khoảng 15 phút lại bị đá về trang đăng nhập | Truy cập bằng `http://IP` thay vì `https://tên-miền`: cookie `refresh_token` có cờ Secure nên chỉ đi qua HTTPS |
| Sau khi bỏ chọn "Ghi nhớ đăng nhập", đóng trình duyệt là phải đăng nhập lại | Đúng thiết kế (cookie phiên); tích "Ghi nhớ" thì giữ 7 ngày kể từ lần dùng gần nhất |
| `docker compose up` báo *required variable … is missing* | Điền biến đó trong `.env` |
| Ổ đĩa đầy | `docker system df`, `docker image prune -f`; kiểm tra `BACKUP_KEEP_DAYS` |
| `docker compose logs app` báo `Cấu hình chưa an toàn` rồi thoát | Ứng dụng từ chối chạy thật với khoá JWT mẫu / ngắn, MySQL root, mật khẩu mẫu hoặc chế độ demo. Đọc các dòng ngay dưới câu đó, sửa `.env` rồi `docker compose up -d` |
| Quên mật khẩu ADMIN (không còn ADMIN nào đăng nhập được) | Ghi một mã băm bcrypt của mật khẩu TẠM thẳng vào CSDL – xem khung ngay dưới bảng |

**Đặt lại mật khẩu ADMIN bằng tay.** Mật khẩu tạm `DoiMatKhauNgay2026` – công khai trong tài liệu này nên **đăng nhập xong phải đổi ngay**.
Chuỗi `$2b$12$…` dưới đây là mã băm bcrypt (cost 12) của đúng mật khẩu đó, đã kiểm tra khớp; ứng dụng đọc được mọi chuỗi `$2a$/$2b$/$2y$`
(dữ liệu demo cũng dùng `$2b$`). Vào MySQL: `docker compose exec mysql mysql -uroot -p qlbh`, rồi **tại dấu nhắc `mysql>`** dán
(thay số điện thoại ADMIN; gõ ở dấu nhắc để shell không hiểu nhầm các ký tự `$`):
```sql
UPDATE account SET pw_hashed = '$2b$12$CmWEA/bgHMPmtydZle.jZu0HDbLIGquAFavT6SpOaDmKlHWCqKCoW', session_version = session_version + 1 WHERE phone = '0900000000';
SELECT phone, LEFT(pw_hashed, 7) AS kieu_bam, is_active FROM account WHERE phone = '0900000000';
exit
```
Phải thấy `Query OK, 1 row affected` (0 row = sai số điện thoại). Rồi đăng nhập bằng mật khẩu tạm → **Đổi mật khẩu** ngay.

## 14. Rủi ro của gói miễn phí và phương án dự phòng

1. **Máy "rảnh" có thể bị thu hồi.** Tài liệu Oracle: máy Always Free bị coi là *idle* nếu trong 7 ngày **đồng thời**
   CPU (phân vị 95) < 20%, mạng < 20%, và (riêng A1) RAM < 20%. Cửa hàng nhỏ dùng rất ít CPU/mạng, nên RAM là điều kiện quyết định:
   chọn **1 OCPU / 6 GB** để MySQL + Java + Docker (~1,2–1,6 GB) chiếm khoảng 20–27% RAM, thay vì 2 OCPU/12 GB (chỉ ~12%).
   Theo dõi bằng `free -m`. Muốn chắc chắn: nâng tài khoản lên **Pay As You Go** – theo tài liệu Oracle, tài nguyên
   Always Free vẫn miễn phí sau khi nâng cấp, chỉ tính tiền phần vượt hạn mức. (Không dùng script "đốt CPU" để lách quy định.)
2. **Hạn mức có thể đổi** (năm 2026 Oracle đã giảm A1 từ 4 OCPU/24 GB xuống 2/12). Theo dõi email Oracle.
3. **Tài khoản bị khoá/xoá** → vì vậy mới cần mục 9 (bản sao ở máy quán) và giữ khoá age ngoài cloud.
4. **Phương án dự phòng:** thuê VPS Ubuntu trả phí (~100–200 nghìn đ/tháng, đúng D02) – làm lại từ mục 3.2 với cùng các file
   `deploy/cloud/`, khôi phục dữ liệu từ bản sao lưu ở máy quán (mục 8.6). Hoặc chuyển sang Cách 1 (`HUONG_DAN_WINDOWS.md`) +
   truy cập từ xa (`HUONG_DAN_APP_VA_TU_XA.md`).
5. **Trang đăng nhập mở ra Internet**: ứng dụng khoá sau 5 lần sai (`design/BAO_MAT.md`), nhưng vẫn nên đặt mật khẩu dài,
   theo dõi Nhật ký lỗi/nhật ký truy cập Caddy. Nếu sau này có tên miền đưa về Cloudflare, có thể đặt thêm Cloudflare Access (OTP email)
   trước trang như Cách 1.

---
*Viết ngày 19/12/2026 cho bản refactor. Đã kiểm tra trong môi trường thử: `docker compose config` hợp lệ với file `.env` mẫu, Caddyfile
`Valid configuration`, `Dockerfile.dockerignore` chỉ gửi `backend/` + `frontend/` và loại `backend/.env`, `sao-luu.sh`/`khoi-phuc.sh` chạy thật
với MySQL 8.0 + lược đồ V0001–V0004 + dữ liệu demo của bản refactor (sao lưu, mã hoá, khôi phục thử/thật), mã băm mật khẩu tạm khớp.
Chưa chạy trên máy Oracle thật và **chưa build được image** (môi trường thử không kéo được image Docker/thư viện Maven) – lần đầu làm theo
hướng dẫn, hãy kiểm tra từng bước bằng các lệnh "Kiểm tra" ở trên.*

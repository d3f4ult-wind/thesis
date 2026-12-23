# deploy/ – Triển khai hệ thống QLBH (bản refactor `E:\thesis`) cho cửa hàng

> Viết ngày 19/12/2026 cho **bản refactor** (Spring Boot 4.0.10, Java 25, JWT, giao diện ở `frontend/`).
> `E:\DoAnTotNghiepWeb\deploy\` là bản viết cho **code gốc** (Spring Boot 3.5, phiên + CSRF) – tên biến môi trường, bảng
> tài khoản và cách đóng gói khác, **không dùng lẫn** hai bộ.
> Bảo mật (mã hoá gì, thuật toán gì, còn thiếu gì) xem `design/BAO_MAT.md`.

## 1. Tóm tắt

- **2 cách đặt máy chủ** (mỗi cách một hướng dẫn từng bước + file cấu hình đã kiểm tra cú pháp/chạy thử được phần nào thì ghi rõ):
  - **Cách 1 – máy tính Windows ở quán**: `HUONG_DAN_WINDOWS.md` (MySQL 8.4 + ứng dụng chạy thành dịch vụ Windows).
  - **Cách 2 – máy chủ cloud**: `HUONG_DAN_CLOUD.md` (Oracle Cloud Always Free, Docker Compose: MySQL + app + Caddy HTTPS).
- **"App" trên điện thoại cho cả 2 cách**: không cần viết app riêng. Giao diện đã **responsive** (Bootstrap 5, thẻ viewport, `@media`
  trong `app.css`) – đúng quyết định D02 trong `design/decisions.md` ("Web responsive thay vì app mobile riêng"). Phiên 19/12 đã thêm
  **manifest + biểu tượng** (`frontend/assets/`) nên điện thoại "cài" được như app (PWA): có biểu tượng trên màn hình chính, mở toàn màn hình.
- **Cách 1 mà chủ quán đi giao hàng xa vẫn dùng được** → `HUONG_DAN_APP_VA_TU_XA.md`: Cloudflare Tunnel (không mở cổng router) +
  Cloudflare Access (chỉ email được phép, mã OTP) + HTTPS; ứng dụng chỉ nghe `127.0.0.1` nên không ai trong Wi-Fi gõ cửa trực tiếp được.
- **(21/12/2026) Sau góp ý của chủ quán:** ảnh sản phẩm lưu **trong MySQL** (bảng `product_image`, migration V0005) nên tự nằm trong
  bản sao lưu – không có thư mục ảnh riêng phải chép (script sao lưu dùng `--hex-blob`). Hoá đơn in thẳng từ trình duyệt
  (trang `invoice.html`: A4, A5, giấy cuộn 80/58 mm), không cần cài phần mềm in; phần đầu hoá đơn lấy từ `APP_SHOP_NAME`,
  `APP_SHOP_DESCRIPTION`, `APP_SHOP_ADDRESS`, `APP_SHOP_PHONE` (để trống thì in dòng chấm).

## 2. Chọn cách nào?

| Tiêu chí | **Cách 1 – Máy quán + Cloudflare Tunnel** | **Cách 2 – Máy chủ cloud** |
|---|---|---|
| Ứng dụng + CSDL nằm ở đâu | PC Windows của quán (dữ liệu **không rời quán**, trừ bản sao lưu mã hoá) | Máy ảo Ubuntu ở trung tâm dữ liệu (Singapore) |
| Chi phí | 0đ phần mềm; **cần mua 1 tên miền** (phí hằng năm, tuỳ đuôi/nhà đăng ký) để dùng Tunnel; tiền điện PC bật 24/7 | 0đ với Oracle Always Free (nếu đăng ký được) + tên miền DuckDNS miễn phí; VPS trả phí ~100–200 nghìn đ/tháng nếu cần (D02) |
| Đi giao hàng dùng điện thoại | **Có**, qua `https://banhang.<tên-miền>` (Tunnel + Access) | **Có**, qua `https://<tên-miền>` |
| PC quán tắt / mất điện / mất Internet | Điện thoại **không dùng được**; PC vẫn bán được qua `http://localhost:8080` nếu chỉ mất Internet (xem giới hạn CDN) | Không ảnh hưởng; điện thoại dùng 4G |
| Đăng nhập từ ngoài | 2 lớp: mã OTP email của Cloudflare Access **rồi** SĐT + mật khẩu của ứng dụng | 1 lớp: SĐT + mật khẩu (trang đăng nhập mở ra Internet – xem hạn chế "chưa giới hạn đăng nhập sai") |
| Mã hoá đường truyền | HTTPS tới Cloudflare + đường hầm mã hoá tới PC (Cloudflare giải mã ở giữa – xem hướng dẫn) | HTTPS đầu-cuối tới máy chủ của mình (Caddy + Let's Encrypt) |
| Mã hoá dữ liệu nằm trên ổ | Tự bật BitLocker / Device Encryption cho PC (hướng dẫn mục 9) | Oracle luôn mã hoá ổ đĩa AES-256 |
| Độ khó | Dễ phần Windows; trung bình phần Cloudflare (làm theo trình hướng dẫn của Cloudflare) | Trung bình (dòng lệnh Linux, Docker, DNS) |
| Khớp quyết định đã chốt | Khác D02/D03 (D02 chọn cloud) → nếu chọn phải ghi quyết định mới vào `design/decisions.md` | **Khớp** D02 (VPS + Docker Compose + HTTPS) và D03 (sao lưu đêm + bản sao về PC quán) |

**Khuyến nghị:**
- **Triển khai thật** – vẫn ưu tiên **Cách 2** vì đúng D02/D03 và không phụ thuộc PC quán; chọn **Cách 1 + Tunnel** khi khách muốn dữ liệu
  nằm tại quán hoặc không đăng ký được cloud. Cả hai dùng chung "app" PWA.
- **Demo nhanh** (cho thầy/khách): `windows\chay-thu.bat` trên laptop, mở `http://localhost:8080`. Muốn cho xem bằng điện thoại 4G
  thì chạy thêm `cloudflared tunnel --url http://localhost:8080` (đường link `https://….trycloudflare.com` ngẫu nhiên, **không có lớp Access**):
  chỉ bật trong lúc demo, **chỉ với CSDL demo**, tắt ngay sau đó – tài khoản demo có mật khẩu công khai trong `REFACTOR.md`.
- Giao diện hiện tải Bootstrap/Bootstrap Icons/Chart.js từ `cdn.jsdelivr.net` và font từ Google Fonts: mất Internet thì trang có thể vỡ bố cục.
  Muốn chạy offline + an toàn hơn: chép các thư viện vào `frontend/assets/vendor/` (đường dẫn `/assets/**` đã được phép tải tự do)
  rồi sửa thẻ `<link>`/`<script>` – việc sửa code, chưa làm (`design/BAO_MAT.md` mục 4).

### 2.1. Chi phí ước tính (tra cứu ngày 21/12/2026, đồng, chưa gồm VAT)

Giả định: PC chạy phần mềm tại quán bật 24/7, tiêu thụ ~50 W (PC văn phòng, tắt màn hình) × giá điện kinh doanh hạ áp giờ bình thường
3.089 đ/kWh (từ 1/11/2026) ≈ **111.000 đ/tháng**; mua 1 bộ lưu điện 1000VA (~1,69 triệu đ); quán đã có sẵn máy (nếu phải mua máy
mới thì cộng thêm giá máy vào các dòng "Tại quán"). Tỷ giá 26.250 đ/USD (Vietcombank bán ra 12/12/2026).

| Phương án | 1 năm | 3 năm |
|---|---:|---:|
| Tại quán, chỉ dùng trên máy quán | ~3,02 triệu | ~5,69 triệu |
| Tại quán + dùng từ xa (Cloudflare Tunnel + Access miễn phí ≤ 50 người), tên miền biz.vn miễn phí 3 năm từ 1/1/2027 cho hộ kinh doanh chưa có tên miền .vn | ~3,02 triệu | ~5,69 triệu |
| Như trên nhưng dùng tên miền .com (~430.000 đ/năm) | ~3,45 triệu | ~6,98 triệu |
| Cloud miễn phí Oracle Always Free (rủi ro: xác minh thẻ, hết máy, máy "rảnh" bị thu hồi) | 0 | 0 |
| VPS Việt Nam giá rẻ 2 nhân/4 GB (Vietnix VPS CHEAP 2, 209.000 đ/tháng) | ~2,51 triệu | ~7,52 triệu |
| VPS Việt Nam 2 nhân/4 GB (CloudFly, 440.000 đ/tháng) | ~5,28 triệu | ~15,84 triệu |
| Viettel IDC gói cơ bản 2 nhân/4 GB (614.000 đ/tháng) | ~7,37 triệu | ~22,10 triệu |
| DigitalOcean Singapore 2 nhân/4 GB (24 USD/tháng) | ~7,56 triệu | ~22,68 triệu |

Chưa tính: Internet và máy dùng để bán hàng (cách nào cũng cần); công cài đặt và kiểm tra sao lưu (cách nào cũng cần một người làm).
Nguồn: giá điện – CafeF (Quyết định 2892/QĐ-BCT); tỷ giá – Thời báo Tài chính VN; UPS – An Phát; tên miền .com – Sapo; biz.vn miễn phí –
Báo Pháp luật VN (Thông tư 149/2026/TT-BTC); Cloudflare Zero Trust Free – cloudflare.com; VPS – bài so sánh của AZDIGI (Vietnix), cloudfly.vn,
GreenNode (Viettel IDC), digitalocean.com. Giá thay đổi theo thời gian và khuyến mãi: kiểm tra lại trước khi chốt.

## 3. Nền tảng cloud miễn phí (kiểm tra ngày 19/12/2026)

Yêu cầu của hệ thống: chạy **Java 25 và MySQL 8** liên tục 24/7, RAM ≥ ~1,5 GB, không "ngủ".

| Nền tảng | Miễn phí những gì | Đánh giá cho QLBH |
|---|---|---|
| **Oracle Cloud Always Free** | Ampere A1: 1.500 OCPU-giờ + 9.000 GB-giờ/tháng (≈ 2 OCPU + 12 GB RAM), 200 GB ổ đĩa, 10 TB dữ liệu ra/tháng; MySQL HeatWave 1 node 50 GB | ✅ **Chọn.** Đủ chạy cả 3 container. Rủi ro: cần thẻ để xác minh, có lúc hết máy A1, máy "rảnh" 7 ngày có thể bị thu hồi, hạn mức từng bị giảm trong 2026 |
| Google Cloud Free Tier | 1 máy e2-micro (chỉ vùng us-west1/us-central1/us-east1), 30 GB ổ chuẩn, 1 GB dữ liệu ra/tháng | ⚠️ Dự phòng: RAM 1 GB quá ít cho MySQL + Java (phải thêm swap), máy ở Mỹ nên chậm hơn |
| AWS Free plan (tài khoản tạo sau 15/7/2025) | 100 USD + tối đa 100 USD tín dụng; gói Free **hết sau 6 tháng** hoặc khi hết tín dụng | ❌ Không còn "miễn phí mãi mãi" |
| Azure for Students | 100 USD tín dụng dùng trong 12 tháng, cần email trường | ⚠️ Chỉ hợp để demo khi còn là sinh viên |
| Render (gói Free) | Web service **ngủ sau 15 phút** không có truy cập; CSDL miễn phí chỉ Postgres và **hết hạn sau 30 ngày** | ❌ Không có MySQL, ứng dụng bán hàng không thể chờ đánh thức |
| Aiven (MySQL Free) | **Đã ngừng**: từ 6/11/2026 không tạo mới; 21/12/2026 tắt và xoá các dịch vụ MySQL miễn phí còn lại | ❌ Không dùng được |

"Vài GB miễn phí" mà đồng nghiệp nói nhiều khả năng là các CSDL miễn phí kiểu Aiven/Render – chỉ có CSDL thì vẫn thiếu chỗ chạy
backend 24/7, và các gói đó đã ngừng/giới hạn như bảng trên.

## 4. Danh sách file

| File | Dùng cho | Nội dung |
|---|---|---|
| `HUONG_DAN_CLOUD.md` | Cách 2 | Oracle → máy ảo → mở cổng → Docker → DuckDNS → chạy → sao lưu → bản sao về quán → giám sát → cập nhật |
| `cloud/docker-compose.yml` | Cách 2 | mysql/app/caddy; MySQL không mở cổng; biến môi trường của bản refactor; tắt Swagger + show-sql |
| `cloud/Dockerfile` (+ `Dockerfile.dockerignore`) | Cách 2 | Maven + JDK 25 → JRE 25 + `frontend/`; user không phải root; **chặn `backend/.env`** khỏi image |
| `cloud/Caddyfile` | Cách 2 | HTTPS tự động, HSTS, header bảo mật, chặn đường dẫn Swagger, nhật ký truy cập |
| `cloud/.env.example` | Cách 2 | Mẫu biến môi trường (không chứa bí mật) |
| `cloud/sao-luu.sh`, `cloud/khoi-phuc.sh` | Cách 2 | Sao lưu mã hoá age + xoay vòng; khôi phục thử/thật (kiểm tra bảng `account`) |
| `cloud/tai-sao-luu-ve-pc.ps1` | Cách 2 (chạy ở PC quán) | Tải bản sao lưu về PC qua SFTP chỉ-đọc |
| `HUONG_DAN_WINDOWS.md` | Cách 1 | MySQL 8.4 → tài khoản ít quyền → JRE 25 + WinSW → dịch vụ (chỉ nghe localhost) → sao lưu → mã hoá ổ đĩa |
| `HUONG_DAN_APP_VA_TU_XA.md` | Cả 2 (phần Tunnel cho Cách 1) | Cài "app" lên điện thoại; Cloudflare Tunnel + Access; bảo mật & mã hoá từng lớp; mất điện thoại thì làm gì |
| `windows/qlbh-service.xml` | Cách 1 | WinSW: biến môi trường bản refactor, `--server.address=127.0.0.1`, tắt Swagger |
| `windows/chay-thu.bat` | Cách 1 | Chạy thử/demo trong cửa sổ dòng lệnh |
| `windows/tao-user-mysql.sql`, `windows/mysql-sao-luu.cnf.example`, `windows/sao-luu.ps1` | Cách 1 | Tài khoản MySQL ít quyền; sao lưu zip + bản ngoài máy mã hoá age |

## 5. Kiểm tra trước khi bàn giao cho khách (cả 2 cách)
- [ ] `.\mvnw.cmd test` đạt trên máy dev (44 ca / 10 lớp sau khi thêm ảnh sản phẩm 21/12/2026); bản triển khai **không** bật profile `demo` (CSDL thật trống, không có tài khoản mật khẩu công khai)
- [ ] Đã điền `APP_SHOP_NAME`, `APP_SHOP_DESCRIPTION`, `APP_SHOP_ADDRESS`, `APP_SHOP_PHONE`; **in thử 1 hoá đơn trên máy in thật của quán** (chọn khổ giấy
      trên trang in, cỡ chữ; trong hộp thoại in chọn đúng khổ giấy, tỷ lệ Mặc định)
- [ ] Thêm thử 1 ảnh sản phẩm, chạy sao lưu rồi khôi phục thử: ảnh vẫn hiện (bảng `product_image` có trong bản sao lưu)
- [ ] `JWT_SECRET` là chuỗi ngẫu nhiên riêng ≥ 32 ký tự (khuyên 64 ký tự hex); `COOKIE_SECURE=true`; `APP_ENV=production`
- [ ] Đổi mật khẩu ADMIN sau lần đăng nhập đầu; xoá `APP_ADMIN_PASSWORD` khỏi cấu hình; mỗi người dùng mật khẩu **≥ 12 ký tự** + PIN riêng
- [ ] `https://…/swagger-ui.html` và `/v3/api-docs` trả **404**; log không còn in câu SQL
- [ ] Ứng dụng dùng tài khoản MySQL riêng (không phải root); MySQL không nghe ra ngoài; Cách 1: `netstat` chỉ thấy `127.0.0.1:8080` và `127.0.0.1:3306`
- [ ] Đã chạy sao lưu + **khôi phục thử thành công** ít nhất 1 lần; bản sao nằm ngoài máy chạy CSDL; khoá age cất 2 nơi
- [ ] Cách 1: đã bật mã hoá ổ đĩa, Access chỉ gồm email của người nhà, đã thử quy trình "mất điện thoại" (khoá tài khoản + thu hồi phiên Access)
- [ ] Bàn giao cho chủ quán: địa chỉ truy cập, cách cài app trên điện thoại, cách báo lỗi, nơi cất mật khẩu/khoá, lịch kiểm tra sao lưu hằng tuần

## 6. Nguồn tham khảo
- Oracle – Always Free Resources: https://docs.oracle.com/en-us/iaas/Content/FreeTier/resourceref.htm
- Oracle – Block Volume Encryption: https://docs.oracle.com/en-us/iaas/Content/Block/Concepts/blockvolumeencryption.htm
- Google Cloud – Compute Engine Free Tier: https://cloud.google.com/free/docs/compute-getting-started
- AWS – Free Tier (tài khoản sau 15/7/2025): https://docs.aws.amazon.com/awsaccountbilling/latest/aboutv2/free-tier.html
- Azure for Students: https://azure.microsoft.com/en-us/pricing/offers/students/
- Render – Deploy for Free: https://render.com/docs/free
- Aiven – MySQL free tier retirement: https://aiven.io/docs/products/mysql/concepts/mysql-free-tier
- Docker Hub – maven (tag `3.9-eclipse-temurin-25`): https://hub.docker.com/_/maven ; eclipse-temurin (tag `25-jre`): https://hub.docker.com/_/eclipse-temurin
- Docker – Install Docker Engine on Ubuntu: https://docs.docker.com/engine/install/ubuntu/
- Caddy – Automatic HTTPS: https://caddyserver.com/docs/automatic-https
- springdoc – thuộc tính `springdoc.api-docs.enabled`, `springdoc.swagger-ui.enabled`: https://springdoc.org/properties.html
- Cloudflare – Private web application (Tunnel + Access): https://developers.cloudflare.com/cloudflare-one/setup/secure-private-apps/private-web-app
- WinSW v2.12.0 – XML config: https://github.com/winsw/winsw/blob/v2.12.0/doc/xmlConfigFile.md
- UptimeRobot – Free plan (cho phép dùng thương mại): https://help.uptimerobot.com/en/articles/11604710-who-should-use-uptimerobot-s-free-plan

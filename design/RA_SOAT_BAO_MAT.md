# Rà soát triển khai bảo mật hệ thống QLBH (`E:\thesis`)

> **Ngày rà soát:** 23/12/2026  
> **Phạm vi:** Toàn bộ mã nguồn `backend/` (Spring Boot 4.0.10, Java 25, MySQL 8), `frontend/` (HTML/JS/CSS, PWA, gồm cả D24 ảnh sản phẩm & D25 in hoá đơn thêm ngày 21/12), và bộ cấu hình triển khai `deploy/` (Cách 1: Windows + Cloudflare Tunnel/Access; Cách 2: Cloud Docker + Caddy).  
> **Tài liệu liên quan:** `design/BAO_MAT.md` (bản tóm tắt & hỏi–đáp bảo vệ GVHD ngày 19/12). Tài liệu này là **bản rà soát kỹ thuật chi tiết theo hiện trạng mã nguồn** để bạn đối chiếu, kiểm tra và quyết định các hạng mục cần gia cố trước khi đưa vào chạy thật.

> ### Trạng thái ngày 26/12/2026
> Bản rà soát bên dưới chụp lại code ngày **23/12**, giữ nguyên để đối chiếu. Đợt sửa 25/12 đã xử lý gần hết 14 mục ở phần 4
> (chi tiết từng mục, đã thử thế nào: `NHAT_KY_SUA_LOI.md` phần 2; bản mô tả hiện tại: `BAO_MAT.md`):
>
> | Mục ở phần 4 | Trạng thái |
> |---|---|
> | 1. Chưa giới hạn đăng nhập sai | ✅ Khoá sau 5 lần, khoá lâu dần tới 24 giờ |
> | 2. Mật khẩu dài hơn 72 byte gây lỗi 500 | ✅ Báo lỗi 400, nói rõ là quá dài |
> | 3. Thư viện CDN chưa có SRI | ✅ Đặt sẵn trong `frontend/assets/vendor/`, không tải từ ngoài nữa |
> | 4. Spring Boot 4.0 sắp hết hỗ trợ | ⚪ Để tới sau khi bảo vệ, trước khi quán dùng thật |
> | 5. Mật khẩu tối thiểu 6 ký tự | ✅ 8 ký tự, chặn loại dễ đoán |
> | 6. Đổi mật khẩu không thu hồi phiên cũ | ✅ Mọi máy khác bị thoát ngay (`session_version`) |
> | 7. Giỏ nháp còn sau khi đăng xuất | ✅ Xoá khi đăng xuất |
> | 8. Trang đăng nhập hiện tài khoản demo | ✅ Chỉ hiện ở chế độ demo |
> | 9. Refresh token chưa xoay vòng, nằm trong RAM | ⚪ Để nguyên, có lý do. Đã thêm `SameSite=Strict`, tối đa 30 ngày, thu hồi được |
> | 10. Chưa có CSP | ✅ Đã có, bỏ hết `onclick` viết trong trang |
> | 11. Địa chỉ máy lấy từ `X-Forwarded-For` | ✅ Lấy địa chỉ kết nối thật |
> | 12. Bộ đếm sai PIN theo phiên | ✅ Đếm theo người bị dò |
> | 13. Thời gian trả lời làm lộ SĐT có tài khoản | ✅ Tốn thời gian như nhau |
> | 14. Swagger và in SQL bật sẵn | ✅ Tắt sẵn |

---

## 1. Tóm tắt đánh giá chung

Hệ thống được thiết kế theo mô hình **phòng thủ nhiều lớp (defense-in-depth)**, tách rõ giữa **chế độ lập trình (dev)** và **chế độ vận hành thật (production)**.

- **Điểm mạnh đã làm tốt trong code:**
  - Phân quyền chặt tại server theo vai trò (`ADMIN` / `OWNER` / `STAFF`), kiểm tra lại trạng thái tài khoản trong CSDL ở **mỗi request** (khoá tài khoản có hiệu lực tức thì).
  - Mật khẩu & mã PIN băm một chiều bằng **BCrypt cost 12**; JWT access token ngắn hạn (15 phút) ký **HMAC-SHA** kết hợp refresh token lưu phía server trong cookie `HttpOnly + Secure + SameSite=Lax + Path=/api/auth`.
  - Chống **SQL Injection** (100% truy vấn tham số hoá, không nối chuỗi), chống **XSS** nhất quán bằng `Ui.esc()` (kể cả trang mới `invoice.html`), cùng nguồn (same-origin, không mở CORS bừa bãi).
  - Tính năng **upload ảnh sản phẩm (D24)** kiểm soát tốt: xác thực định dạng bằng **magic bytes** (chặn `.svg` / file giả mạo đuôi), chặn dung lượng 3 lớp (Multipart → Service → MySQL `CHECK`), ảnh nằm sau xác thực (tải qua `Api.blob()` có Bearer token).
  - Lỗi bất ngờ (500) được che giấu chi tiết kỹ thuật khỏi trình duyệt, trả mã `E-XXXXXX` và lưu vào bảng `error_log` chỉ `ADMIN` xem được.
  - Cấu hình `deploy/` (cả Cloud lẫn Windows) được làm rất bài bản: ẩn MySQL & app khỏi Internet, user CSDL ít quyền, HTTPS/TLS, tắt Swagger & `show-sql`, sao lưu tự động mã hoá bằng **age** (khoá bí mật tách khỏi server).
- **Những lỗ hổng / điểm còn thiếu cần lưu ý trước khi bàn giao thật:**
  - **Mức Cao:** Chưa giới hạn số lần đăng nhập sai (brute-force); lỗi **bcrypt > 72 byte** (DTO cho phép tới 100 ký tự); thư viện CDN (`jsdelivr`, Google Fonts) chưa có SRI hoặc tự lưu cục bộ; **Spring Boot 4.0.10 sắp hết hỗ trợ OSS (31/12/2026)**.
  - **Mức Trung bình:** Mật khẩu tối thiểu mới 6 ký tự; đổi mật khẩu không tự thu hồi phiên (refresh token) đang hoạt động trên máy khác; giỏ nháp (`localStorage` chứa tên/SĐT khách) không xoá khi đăng xuất; `login.html` đang hiển thị sẵn khối tài khoản demo; refresh token chưa xoay vòng và mất khi restart server.
  - **Mức Thấp:** Chưa có header `Content-Security-Policy` (còn 1 chỗ `onclick=` ở `sale.js`); `BaseController.getClientIp()` ưu tiên đọc trực tiếp `X-Forwarded-For`; timing khác nhau khi đăng nhập SĐT không tồn tại; cấu hình mặc định trong `application.properties` vẫn mở Swagger & `show-sql` (phụ thuộc tham số lúc deploy).

---

## 2. Kiến trúc bảo mật theo từng lớp

```text
[Trình duyệt / Điện thoại PWA]
   │  HTTPS (TLS 1.2/1.3)
   │  ├─ Cách 1 (PC quán): Cloudflare Edge + Access (Email OTP) ══ Tunnel mã hoá ══▶ cloudflared (127.0.0.1)
   │  └─ Cách 2 (Cloud)  : Caddy (Let's Encrypt + HSTS + chặn Swagger) ── mạng web ──▶ app:8080
   ▼
[Spring Security Filter Chain]
   │  • Stateless, tắt FormLogin / HTTP Basic / CSRF
   │  • JwtAuthFilter: xác thực chữ ký JWT -> truy vấn lại bảng account trong DB
   │  • AuthorizeHttpRequests: phân quyền URL + HTTP Method (ADMIN / OWNER / STAFF)
   ▼
[Controller & Service & Validation]
   │  • Bean Validation (@Valid), kiểm tra nghiệp vụ, magic bytes cho ảnh (D24)
   │  • GlobalExceptionHandler -> ProblemDetail chuẩn hoá, ghi error_log cho lỗi 500
   ▼
[MySQL 8.4 (chỉ nghe 127.0.0.1 / mạng Docker nội bộ kín)]
   │  • Kết nối JDBC qua TLS mặc định (sslMode=PREFERRED)
   │  • User riêng qlbh_app (chỉ quyền qlbh.*), sao lưu dùng qlbh_backup (chỉ đọc)
   │  • Dữ liệu trên đĩa: AES-256 (Oracle) / BitLocker (PC quán)
   │  • Bản sao lưu rời máy: mã hoá age (X25519 + ChaCha20-Poly1305)
```

---

## 3. Chi tiết triển khai bảo mật theo từng hạng mục

### 3.1. Xác thực (Authentication), Mật khẩu, PIN và Phiên đăng nhập

| Thành phần | Cách triển khai thực tế | Tệp nguồn | Trạng thái |
|---|---|---|---|
| **Băm mật khẩu & mã PIN** | Dùng `BCryptPasswordEncoder(12)` (cost 12 = $2^{12}$ vòng, salt ngẫu nhiên 128-bit nhúng sẵn trong chuỗi băm `$2a$12$...`). Không lưu mật khẩu/PIN dạng rõ, không dùng mã hoá hai chiều. | `shared/encrypt/Encrypt.java`, `service/account/AccountService.java` | ✅ Tốt (còn lỗi 72 byte ở mục 4) |
| **Access Token (JWT)** | Ký đối xứng bằng `jjwt 0.12.6` (`Keys.hmacShaKeyFor`), đọc khoá từ biến môi trường `JWT_SECRET` (không có giá trị mặc định). Với khoá 64 ký tự hex (production) → thuật toán **HS512**; khoá < 256 bit bị jjwt từ chối. Hạn sống **15 phút** (`900_000 ms`). Lưu ở `sessionStorage["access_token"]`, gửi qua header `Authorization: Bearer ...`. | `service/auth/JWTService.java`, `shared/constant/Expiration.java`, `frontend/js/api.js` | ✅ Tốt *(ghi chú nhỏ: `JWTService` đang encodeBase64 rồi decodeBase64 ngay chuỗi `jwtSecret`, không gây lỗi nhưng hơi thừa)* |
| **Refresh Token & Cookie** | Chuỗi `UUID.randomUUID()` lưu phía server trong **Caffeine in-memory cache** (`refresh_token:<uuid> -> RefreshSession{accountId, rememberMe}`), hạn trượt **7 ngày** (`604_800_000 ms`). Cookie `refresh_token` đặt đủ cờ bảo vệ: `HttpOnly`, `Secure` (theo `COOKIE_SECURE`), `SameSite=Lax`, `Path=/api/auth`. Không tích "Ghi nhớ" → session cookie (đóng trình duyệt mất). | `service/auth/AuthService.java`, `service/cache/CacheService.java` | ✅ Khá tốt (chưa xoay vòng; mất phiên khi restart) |
| **Thu hồi phiên / Khoá tài khoản tức thì** | `JwtAuthFilter` (gắn trước `UsernamePasswordAuthenticationFilter`) giải mã JWT rồi **đọc lại `Account` từ DB ở mọi request**. Nếu tài khoản bị khoá (`isActive = false`) → trả ngay `401 ACCOUNT_DISABLED`, frontend tự gọi `/api/auth/logout` và đá về `/login.html?disabled`. Khi refresh, nếu tài khoản bị khoá cũng huỷ phiên ngay. | `middleware/JwtAuthFilter.java`, `service/auth/AuthService.java`, `frontend/js/api.js` | ✅ Rất tốt |
| **Đăng nhập lỗi (chống dò tài khoản)** | Sai SĐT hay sai mật khẩu đều trả chung `401 BAD_CREDENTIALS` (*"Số điện thoại hoặc mật khẩu không đúng"*). Tài khoản bị khoá chỉ báo `ACCOUNT_DISABLED` **sau khi** vượt qua bước khớp mật khẩu (không lộ trạng thái khoá nếu nhập sai mật khẩu). | `service/auth/AuthService.java` (`login`) | ⚠️ Ổn về thông báo, còn chênh lệch thời gian phản hồi & chưa giới hạn thử sai |
| **Đổi người bằng PIN trên máy chung** | Chỉ đổi sang `OWNER`/`STAFF` đang hoạt động và có PIN (không đổi sang `ADMIN`). Mọi lỗi đều trả chung `403 PIN_INVALID`. **Sai 5 lần liên tiếp → khoá đổi người 5 phút (`429 PIN_BLOCKED`)** (cấu hình `app.pin.max-attempts=5`, `app.pin.block-minutes=5`). | `service/auth/AuthService.java` (`switchAccount`, `registerFailure`) | ✅ Tốt (lưu ý bộ đếm gắn theo phiên trình duyệt, không theo tài khoản đích) |
| **Tài khoản ADMIN khởi tạo** | Không có mật khẩu cứng trong code. Lần chạy đầu khi bảng `account` trống, `InitialDataRunner` đọc `APP_ADMIN_PHONE` và `APP_ADMIN_PASSWORD` từ biến môi trường; nếu thiếu → ném `IllegalStateException` dừng khởi động. | `config/InitialDataRunner.java` | ✅ Rất tốt |

---

### 3.2. Phân quyền (Authorization / RBAC)

Phân quyền được thực thi **tập trung ở phía server** tại `config/SecurityConfig.java` (ẩn nút ở frontend chỉ mang tính trải nghiệm). Quyền và vai trò thực tế lấy từ DB qua `JwtAuthFilter` (không tin claim `roleCode` cũ trong JWT).

| Nhóm đường dẫn / Method | Vai trò được phép | Ghi chú |
|---|---|---|
| `/`, `/*.html`, `/css/**`, `/js/**`, `/assets/**`, `/img/**`, `/favicon.ico` | Công khai (`permitAll`) | Trang tĩnh không chứa dữ liệu nghiệp vụ; trình duyệt mở trang rồi gọi `/api/auth/me` xác thực. |
| `/api/auth/login`, `/api/auth/refresh`, `/api/auth/logout` | Công khai (`permitAll`) | `JwtAuthFilter` cũng bỏ qua 3 đường dẫn này (`SKIP_PATHS`). |
| `/v3/api-docs/**`, `/swagger-ui/**`, `/swagger-ui.html`, `/error` | Công khai (`permitAll`) | **Bắt buộc tắt** khi chạy production bằng cờ `--springdoc.*=false` (và chặn thêm ở Caddy). |
| `/api/auth/**` còn lại (`me`, `me/password`, `me/pin`, `switchable-users`, `switch`) | Đã đăng nhập (mọi vai trò) | Tự đổi mật khẩu/PIN yêu cầu nhập đúng mật khẩu hiện tại. |
| `/api/admin/**` (tài khoản, nhật ký lỗi) | Chỉ `ADMIN` | Chặn tự khoá mình, chặn khoá `ADMIN` cuối cùng, chặn đổi vai trò từ/sang `ADMIN`. |
| `/api/reports/**` (doanh thu, bán chạy, bán chậm, lợi nhuận, xuất Excel) | Chỉ `OWNER` | `ADMIN` và `STAFF` đều bị chặn `403`. |
| `POST /api/orders/*/cancel`, `POST /api/inventory/adjustments` | Chỉ `OWNER` | Huỷ đơn và điều chỉnh tồn kho chỉ chủ quán làm được. |
| `POST/PUT/DELETE` trên `/api/categories/**`, `/api/suppliers/**`, `/api/products/**`, `/api/sellers/**` | Chỉ `OWNER` | Gồm luôn `POST`/`DELETE /api/products/{id}/image` (D24). |
| `/api/**` còn lại (bán hàng, xem đơn, nhập kho, xem danh mục, `GET /api/products/{id}/image`, `GET /api/shop`) | `OWNER` hoặc `STAFF` | `ADMIN` không được thao tác bán hàng / xem kho. |
| Mọi đường dẫn khác (`anyRequest`) | `authenticated()` | Nguyên tắc mặc định chặn (deny-by-default). |

---

### 3.3. Chống lỗ hổng Web & Dữ liệu đầu vào (SQLi, XSS, CSRF, CORS, Upload)

| Hạng mục | Cơ chế đã triển khai | Kiểm chứng trong mã nguồn |
|---|---|---|
| **SQL Injection** | Toàn bộ truy vấn dùng Spring Data JPA và `@Query` dạng chuỗi hằng lúc biên dịch với tham số đặt tên (`:from`, `:to`, `:ids`, `:limit`…). Không dùng `EntityManager`, `JdbcTemplate` hay nối chuỗi SQL. | Đã quét toàn bộ `backend/src/main/java`: có 12 câu `@Query` (trong `ProductRepository`, `SalesOrderRepository`, `ProductImageRepository`), 100% tham số hoá. |
| **XSS (Cross-Site Scripting)** | Giao diện dựng HTML qua `innerHTML` nhưng mọi dữ liệu từ server hoặc người dùng đều đi qua hàm `Ui.esc()` (chuyển `& < > " '` thành HTML entities) hoặc gán bằng `textContent`. Đã kiểm tra cả trang mới `invoice.js` (tên cửa hàng, ngành hàng, tên/SĐT/địa chỉ khách, tên hàng, đơn vị đều qua `Ui.esc()`). | `frontend/js/ui.js`, `frontend/js/invoice.js`, `frontend/login.html` (`textContent`). |
| **Upload ảnh sản phẩm (D24)** | 1. Xác định loại ảnh bằng **magic bytes** đầu file (`FF D8 FF` JPEG, 8 byte PNG, `RIFF....WEBP`), bỏ qua hoàn toàn tên file & `Content-Type` từ client → chặn `.svg` (XSS), `.html`, file thực thi giả mạo.<br>2. Chặn dung lượng 3 lớp: Spring Multipart (`2 MB` / request `3 MB`) → `ProductImageService` (`≤ 1 MB`, trả `413 IMAGE_TOO_LARGE`) → MySQL `CHECK` constraint (`V0005`).<br>3. Đọc ảnh (`GET /api/products/{id}/image`) nằm sau đăng nhập, trả `Content-Type` đã chuẩn hoá từ DB và `Cache-Control: private, max-age=31536000` (proxy trung gian không cache). | `service/catalog/ProductImageService.java`, `controller/CatalogController.java`, `db/migration/V0005__create_product_image.sql`, `application.properties`, `frontend/js/api.js` (`upload`, `blob`). |
| **CSRF** | Tắt CSRF token (`csrf.disable()`). An toàn có cơ sở vì: API nghiệp vụ xác thực bằng header `Authorization: Bearer` (trình duyệt không tự đính kèm từ trang lạ); cookie duy nhất (`refresh_token`) chỉ gửi tới `/api/auth`, có `SameSite=Lax` (chặn POST cross-site) và phản hồi JSON không đọc được từ nguồn khác. | `config/SecurityConfig.java`, `service/auth/AuthService.java`. |
| **CORS** | Backend phục vụ luôn thư mục tĩnh `frontend/` trên **cùng origin** (`spring.web.resources.static-locations`). Không cấu hình mở CORS → trình duyệt áp dụng nghiêm ngặt Same-Origin Policy. | `application.properties`. |
| **Kiểm tra đầu vào (Validation)** | Dùng Bean Validation (`@Valid`, `@NotBlank`, `@Pattern`, `@Size`, `@Positive`...) ở DTO, kiểm tra ràng buộc nghiệp vụ ở Service, cộng thêm ràng buộc `CHECK`/`UNIQUE`/`FK` ở MySQL và khoá bi quan `PESSIMISTIC_WRITE` (`SELECT ... FOR UPDATE`) chống ghi đè đồng thời khi huỷ đơn / thu nợ. | `dto/**`, `repository/order/SalesOrderRepository.java`, `db/migration/V0001–V0005`. |

---

### 3.4. Xử lý lỗi, Nhật ký (Logging) và Dữ liệu cá nhân

- **Che giấu lỗi nội bộ:** `GlobalExceptionHandler.handleAllExceptions` bắt mọi lỗi 500 bất ngờ, lưu đầy đủ stack trace vào bảng `error_log` (trong transaction `REQUIRES_NEW` tách biệt) và chỉ trả cho trình duyệt câu tiếng Việt chung kèm mã ngẫu nhiên `E-XXXXXX` (sinh bằng `SecureRandom`). Không lộ stack trace, tên bảng hay câu SQL ra giao diện.
- **Lọc lỗi không gây nhiễu:** Các lỗi 4xx (kể cả `MaxUploadSizeExceededException` trả `413 IMAGE_TOO_LARGE` và `NoResourceFoundException` trả `404`) và `ClientAbortException` không bị ghi nhầm vào `error_log`.
- **Giảm thiểu dữ liệu cá nhân (PII):** Tên/SĐT khách trên đơn là tuỳ chọn; địa chỉ khách ở trang in hoá đơn (`invoice.html`) chỉ dùng để in, không lưu vào CSDL; `localStorage` của `invoice.js` chỉ lưu khổ giấy/cỡ chữ.

---

### 3.5. Bảo mật hạ tầng, CSDL, Bí mật và Sao lưu (`deploy/`)

| Hạng mục | Cách 1 – Máy tính Windows ở quán (`deploy/windows/`) | Cách 2 – Máy chủ Cloud (`deploy/cloud/`) |
|---|---|---|
| **Bí mật cấu hình** | Lưu trong `C:\QLBH\qlbh-service.xml`; khoá quyền thư mục bằng `icacls` chỉ cho `Administrators` + `SYSTEM` đọc; không chép `backend/.env` lên máy quán. | Lưu trong `deploy/cloud/.env` quyền `chmod 600`; `Dockerfile.dockerignore` chặn mọi `**/.env` không cho vào image; `git archive` loại file chưa commit. |
| **Cô lập mạng** | Ứng dụng chạy `--server.address=127.0.0.1`; MySQL đặt `bind-address=127.0.0.1` + không mở Firewall; router **không mở cổng nào**. | MySQL không có `ports:` và nằm trong mạng Docker `backend` (`internal: true`); `app` không có `ports:`; chỉ `caddy` mở cổng `80/443`. |
| **Mã hoá đường truyền** | Điện thoại ↔ Cloudflare: HTTPS TLS 1.2/1.3 (bật Always Use HTTPS); Cloudflare ↔ PC: đường hầm mã hoá `cloudflared`; App ↔ MySQL: TLS mặc định (`sslMode=PREFERRED`). *(Lưu ý: Cloudflare giải mã TLS ở giữa.)* | Điện thoại ↔ Caddy: HTTPS đầu-cuối (Let's Encrypt tự động) + HSTS 1 năm + header `Referrer-Policy`, `Permissions-Policy`, ẩn header `Server`; App ↔ MySQL: TLS trong mạng nội bộ Docker. |
| **Lớp chặn cửa trước** | **Cloudflare Access**: chỉ email trong danh sách + mã OTP (bù cho việc app chưa giới hạn đăng nhập sai). | Chưa có lớp chặn ngoài (trang đăng nhập mở ra Internet). |
| **Quyền tối thiểu (Least Privilege)** | MySQL tách 2 user: `qlbh_app` (`ALL` trên `qlbh.*`), `qlbh_backup` (`SELECT, SHOW VIEW, TRIGGER, LOCK TABLES`). Nhân viên dùng Windows Standard User. | Container `app` chạy bằng user non-root `qlbh` (`nologin`), `no-new-privileges:true`, thư mục `frontend/` thuộc `root` (app chỉ đọc). Tài khoản `saoluu` bị nhốt SFTP chroot chỉ đọc (`internal-sftp -R`). |
| **Tắt chế độ dev ở Prod** | Truyền trực tiếp cờ dòng lệnh trong `qlbh-service.xml`: `APP_ENV=production`, `COOKIE_SECURE=true`, `--spring.jpa.show-sql=false`, `--springdoc.*=false`. | Truyền trong `docker-compose.yml` + chặn thêm `/swagger-ui*`, `/v3/api-docs*` trả 404 ngay tại `Caddyfile`. |
| **Mã hoá dữ liệu nghỉ (At-rest)** | Yêu cầu chủ quán tự bật **BitLocker / Device Encryption** (XTS-AES) cho ổ `C:`. | Oracle Cloud mặc định mã hoá ổ đĩa **AES-256**. |
| **Sao lưu & Khôi phục** | `sao-luu.ps1` chạy 21:30 hằng ngày (`--single-transaction`, kiểm tra `-- Dump completed`): lưu `.zip` trong máy + bản ngoài máy (USB/Drive) mã hoá bằng **age** (X25519 + ChaCha20-Poly1305); khoá bí mật cất ngoài máy. | `sao-luu.sh` chạy cron 2h sáng, nén gzip + mã hoá **age** (chỉ giữ khoá công khai trên server); PC quán tự kéo bản sao về qua `tai-sao-luu-ve-pc.ps1` (SFTP chỉ đọc); có `khoi-phuc.sh` chế độ thử & thật. |

---

## 4. Các điểm yếu / hạn chế còn tồn tại & Đề xuất khắc phục

Sắp xếp theo **mức độ ưu tiên giảm dần** để bạn dễ lên kế hoạch sửa trước khi triển khai thật:

### Mức ưu tiên CAO (nên xử lý trước hoặc ngay khi lên Production)

1. **Chưa giới hạn số lần đăng nhập sai (Brute-force `/api/auth/login`)**
   - *Hiện trạng:* `AuthService.login()` chưa đếm số lần sai mật khẩu (chỉ có giới hạn cho mã PIN). Nếu triển khai Cách 2 (mở thẳng ra Internet), kẻ xấu có thể thử dò mật khẩu liên tục.
   - *Khuyến nghị:* Dùng sẵn `CacheService` (Caffeine) để đếm số lần sai theo `phone` và/hoặc IP (ví dụ sai 5–10 lần → khoá 15 phút, trả `429` và ghi log cảnh báo).
2. **Lỗi mật khẩu dài > 72 byte với BCrypt (`CVE-2025-22228`)**
   - *Hiện trạng:* `CreateAccountRequest`, `ChangePasswordRequest`, `ResetPasswordRequest` đang cho phép `@Size(min = 6, max = 100)` **ký tự**, trong khi Spring Security mới ném `IllegalArgumentException` (gây lỗi 500) nếu mật khẩu vượt quá **72 byte UTF-8** (đặc biệt dễ dính nếu người dùng gõ tiếng Việt có dấu).
   - *Khuyến nghị:* Kiểm tra độ dài byte UTF-8 `≤ 72` (hoặc giảm `@Size(max = 64)` kèm thông báo rõ ràng) để trả lỗi `400` thay vì `500`.
3. **Thư viện frontend tải từ CDN chưa có SRI (và phụ thuộc Internet)**
   - *Hiện trạng:* Các file HTML (`login.html`, `invoice.html`, các trang chính) tải Bootstrap 5.3.3, Bootstrap Icons 1.11.3, Chart.js 4.4.4 từ `cdn.jsdelivr.net` và font từ Google Fonts mà **không có thuộc tính `integrity="..." crossorigin="anonymous"`**. Nếu CDN bị tấn công chuỗi cung ứng, mã độc có thể đọc `sessionStorage["access_token"]`. Ngoài ra mất Internet ở Cách 1 sẽ vỡ giao diện.
   - *Khuyến nghị:* Tốt nhất là **tải các file thư viện về đặt trong `frontend/assets/vendor/`** (vừa an toàn chuỗi cung ứng, vừa chạy được offline); tối thiểu phải gắn SRI hash (`integrity`).
4. **Spring Boot `4.0.10` sắp hết hỗ trợ mã nguồn mở (31/12/2026)**
   - *Hiện trạng:* `backend/pom.xml` đang dùng `spring-boot-starter-parent` `4.0.10`. Sau 31/12/2026 nhánh 4.0 không còn bản vá bảo mật miễn phí.
   - *Khuyến nghị:* Nâng lên nhánh `4.1.x` hoặc `4.2.x` mới nhất, kiểm tra tương thích `springdoc` rồi chạy lại toàn bộ unit test.

### Mức ưu tiên TRUNG BÌNH

5. **Độ dài mật khẩu tối thiểu còn ngắn (`min = 6`)**
   - *Hiện trạng:* DTO chỉ yêu cầu tối thiểu 6 ký tự.
   - *Khuyến nghị:* Nâng lên tối thiểu **8–12 ký tự** trong code (và khi bàn giao quy định chủ quán đặt ≥ 12 ký tự).
6. **Đổi mật khẩu / Reset mật khẩu không tự thu hồi các phiên đang đăng nhập**
   - *Hiện trạng:* `AccountService.changeOwnPassword` và `resetPassword` chỉ cập nhật `pwHashed`; các `refresh_token` đang lưu trong `CacheService` của thiết bị khác vẫn sống tối đa 7 ngày (trừ khi khoá tài khoản hoặc khởi động lại server).
   - *Khuyến nghị:* Lưu kèm danh sách token theo `accountId` (hoặc lưu mốc `passwordChangedAt` để so với `iat` của JWT / `createdAt` của `RefreshSession`) để khi đổi/reset mật khẩu là đá toàn bộ phiên cũ.
7. **Giỏ hàng nháp trong `localStorage` không bị xoá khi đăng xuất**
   - *Hiện trạng:* `sale.js` lưu `customerName`, `customerPhone`, `note` vào `localStorage["qlbh_sale_draft_v1"]`. `Api.logout()` chỉ xoá `sessionStorage["access_token"]`, không xoá `DRAFT_KEY` → người dùng kế tiếp trên máy chung vẫn thấy thông tin khách của đơn nháp trước đó.
   - *Khuyến nghị:* Xoá `qlbh_sale_draft_v1` trong `Api.logout()` (hoặc chuyển giỏ nháp sang `sessionStorage`).
8. **Khối "Tài khoản dùng thử (chế độ Demo)" đang nằm cố định trong `login.html`**
   - *Hiện trạng:* [login.html](file:///e:/thesis/frontend/login.html#L78-L114) luôn hiển thị nút mở danh sách SĐT + mật khẩu mẫu (`0900000000 / admin123`, `0900000001 / bo123`...) kể cả khi chạy production. Dù không đăng nhập được trên DB thật, việc phơi gợi ý tài khoản mẫu trên bản thật thiếu chuyên nghiệp và dễ gây nhầm lẫn.
   - *Khuyến nghị:* Ẩn mặc định khối này, chỉ bật khi backend báo đang chạy profile `demo` (hoặc gỡ bỏ khỏi bản build production).
9. **Refresh token chưa xoay vòng (rotation) và lưu trong RAM**
   - *Hiện trạng:* Cookie refresh bị lộ dùng được tới khi hết hạn/đăng xuất; khởi động lại ứng dụng là mọi người phải đăng nhập lại.
   - *Khuyến nghị:* Chấp nhận được cho quy mô 1 cửa hàng nhỏ; nếu mở rộng sau này thì xoay vòng refresh token + lưu dạng băm trong bảng CSDL.

### Mức ưu tiên THẤP (nên làm để hoàn thiện)

10. **Chưa có header `Content-Security-Policy` (CSP):** Còn 1 chỗ inline event handler tại `frontend/js/sale.js` dòng 438 (`onclick="..."`). Đổi sang `addEventListener` rồi cấu hình thêm CSP (đặc biệt sau khi gom thư viện CDN về `/assets/vendor/`).
11. **Lấy IP client trong log (`BaseController.getClientIp`):** Hiện đang ưu tiên đọc thẳng header `X-Forwarded-For` trước `request.getRemoteAddr()`. Khi triển khai đã bật `server.forward-headers-strategy=native`, nên tin `request.getRemoteAddr()` thay vì tự cắt `X-Forwarded-For` (tránh bị client giả mạo header khi gửi log).
12. **Bộ đếm sai PIN gắn theo phiên trình duyệt:** Người đã biết mật khẩu có thể đăng xuất/đăng nhập lại để có thêm 5 lượt thử PIN. Có thể đổi sang đếm theo `targetAccountId` kết hợp phiên.
13. **Chênh lệch thời gian phản hồi khi đăng nhập (User Enumeration nhẹ):** SĐT không tồn tại trả lỗi ngay, còn SĐT tồn tại phải chạy BCrypt (~200 ms). Có thể chạy `Encrypt.matches` với một hash giả khi không tìm thấy tài khoản.
14. **Cấu hình mặc định trong `application.properties`:** Hiện đang bật sẵn `spring.jpa.show-sql=true` và Swagger. Nên đảo ngược: **mặc định tắt** trong `application.properties`, chỉ bật ở file `application-dev.properties` để lỡ chạy thiếu cờ ở production vẫn an toàn.

---

## 5. Danh sách tự kiểm tra trước khi bàn giao thật

- [ ] Không bật profile `demo`; đã xoá/ẩn khối tài khoản demo trong `login.html` (nếu cần).
- [ ] `JWT_SECRET` sinh ngẫu nhiên 64 ký tự hex; `COOKIE_SECURE=true`; `APP_ENV=production`.
- [ ] Đã đăng nhập `ADMIN`, đổi mật khẩu ngay (≥ 12 ký tự) và **xoá trắng `APP_ADMIN_PASSWORD`** trong `.env` / `qlbh-service.xml`.
- [ ] Kiểm tra `/swagger-ui.html` và `/v3/api-docs` trả **404**; log ứng dụng không in câu SQL.
- [ ] MySQL dùng tài khoản riêng (`qlbh_app`), không nghe ra ngoài (`127.0.0.1` hoặc mạng Docker `internal: true`).
- [ ] Đã chạy sao lưu + **khôi phục thử thành công**; khoá bí mật `age` lưu ngoài máy chủ ở 2 nơi.
- [ ] Nếu triển khai Cách 1: đã bật BitLocker/Device Encryption, khoá quyền `C:\QLBH`, cấu hình Cloudflare Access chỉ gồm email người nhà và thử quy trình khoá tài khoản + thu hồi phiên khi mất điện thoại.

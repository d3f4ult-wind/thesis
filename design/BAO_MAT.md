# Bảo mật CSDL và backend (bản refactor `E:\thesis`) – trả lời câu hỏi của GVHD

> Câu hỏi (buổi demo 19/12/2026): *"Security của database và backend đã thực sự chắc chắn chưa, mã hoá thế nào, phương thức gì?"*
> File này viết cho **bản refactor** (đăng nhập JWT, Spring Boot 4.0.10, Java 25). Bản `E:\DoAnTotNghiepWeb\docs\BAO_MAT.md` mô tả code gốc
> (phiên + CSRF + remember-me) – **khác cơ chế**, đừng trả lời lẫn hai bản.
> Gồm: (0) câu trả lời nói trong 1–2 phút, (1–2) "băm/mã hoá/ký cái gì, bằng thuật toán gì", (3) đối chiếu OWASP Top 10:2025,
> (4) hạn chế còn lại + kế hoạch, (5) câu hỏi phản biện hay gặp. Mọi điểm "đã có" đều chỉ ra được trong code/cấu hình (đã đọc lại code 19/12);
> điểm nào chưa làm thì ghi rõ là chưa làm. Cách triển khai an toàn: `deploy/` (README, HUONG_DAN_*).

## 0. Trả lời ngắn (1–2 phút)

> Thưa thầy, em không khẳng định hệ thống "chắc chắn tuyệt đối" – không hệ thống nào như vậy. Em bảo vệ theo **nhiều lớp** và đối chiếu
> với **OWASP Top 10 bản 2025**:
> 1. **Mật khẩu và mã PIN không được mã hoá mà được băm một chiều bằng bcrypt cost 12** (lớp `Encrypt` dùng `BCryptPasswordEncoder(12)`),
>    mỗi lần băm một salt ngẫu nhiên. Không ai giải ngược được, kể cả người quản trị CSDL; đăng nhập là băm lại rồi so sánh.
> 2. **Đăng nhập bằng JWT**: đúng SĐT + mật khẩu thì server cấp **access token JWT ký bằng HMAC-SHA-512** (khoá bí mật lấy từ biến môi trường
>    `JWT_SECRET`, không nằm trong mã nguồn), sống **15 phút**, gửi qua header `Authorization`. Kèm **refresh token** là chuỗi ngẫu nhiên lưu ở
>    server, nằm trong cookie **HttpOnly + Secure + SameSite=Lax**, chỉ gửi tới `/api/auth`, hạn 7 ngày → đăng xuất hay khoá tài khoản là
>    **thu hồi được**, không phải chờ token hết hạn.
> 3. **Phân quyền ở server** cho từng nhóm API theo vai trò ADMIN/CHỦ/NHÂN VIÊN; **mỗi yêu cầu đọc lại tài khoản từ CSDL** nên khoá tài khoản
>    hay đổi vai trò có hiệu lực ngay.
> 4. **Đường truyền**: khi triển khai, mọi truy cập đi qua **HTTPS (TLS 1.2/1.3)** – trên cloud là Caddy + Let's Encrypt + HSTS; cài ở máy quán
>    thì qua Cloudflare Tunnel, có thêm lớp **Cloudflare Access** (mã OTP email) chặn người lạ trước khi tới trang đăng nhập.
> 5. **CSDL**: cổng MySQL không mở ra ngoài, ứng dụng dùng **tài khoản MySQL riêng chỉ có quyền trên CSDL qlbh**, kết nối ứng dụng–MySQL dùng TLS;
>    ổ đĩa được mã hoá (cloud: **AES-256** của Oracle; máy quán: **BitLocker**); **bản sao lưu mã hoá bằng age** (X25519 + ChaCha20-Poly1305),
>    khoá giải mã không để trên máy chủ.
> 6. **Ứng dụng**: chống **SQL injection** bằng truy vấn tham số hoá, chống **XSS** bằng escape trước khi hiển thị, lỗi bất ngờ chỉ trả câu chung
>    kèm mã `E-XXXXXX` (chi tiết nằm ở Nhật ký lỗi của ADMIN).
>
> Những điểm em biết là **còn hạn chế** và đã có kế hoạch: chưa giới hạn số lần đăng nhập sai; mật khẩu tối thiểu mới 6 ký tự và chưa chặn mật khẩu
> dài quá 72 byte của bcrypt; thư viện giao diện tải từ CDN chưa có kiểm tra toàn vẹn (SRI); refresh token chưa xoay vòng; Spring Boot 4.0 hết
> hỗ trợ miễn phí ngày 31/12/2026 nên cần nâng lên 4.2.

## 1. Băm, mã hoá, ký – ba thứ khác nhau (hội đồng hay hỏi)

| Kỹ thuật | Đảo ngược được không | Mục đích | Trong QLBH dùng ở đâu |
|---|---|---|---|
| **Băm (hash) chậm có salt** | Không (một chiều) | Lưu mật khẩu: chỉ cần **kiểm tra** đúng/sai, không cần biết mật khẩu gốc | Mật khẩu, PIN – bcrypt cost 12 |
| **Mã hoá (encrypt)** | Có, nếu có **khoá** | Giữ **bí mật** dữ liệu cần đọc lại | HTTPS/TLS, đường hầm Cloudflare, TLS ứng dụng↔MySQL, ổ đĩa (AES-256 / BitLocker XTS-AES), bản sao lưu (age) |
| **Ký bằng khoá bí mật (MAC)** | Không cần đảo | Chống **sửa giả** (toàn vẹn), **không giấu** nội dung | Access token JWT – HMAC-SHA-512: ai sửa `roleCode` trong token là sai chữ ký, server từ chối |

- Vì sao **không** mã hoá mật khẩu bằng AES? Mã hoá đảo ngược được: lộ khoá là lộ **toàn bộ** mật khẩu. Băm một chiều thì CSDL bị lấy cắp vẫn
  không có mật khẩu gốc.
- Vì sao **bcrypt** mà không SHA-256? SHA-256 rất nhanh (GPU thử hàng tỷ lần/giây); bcrypt **cố ý chậm** (cost 12 = 2^12 vòng biến đổi khoá)
  và có **salt ngẫu nhiên** riêng cho từng mật khẩu → hai người cùng mật khẩu vẫn ra hai chuỗi băm khác nhau, bảng tra sẵn (rainbow table) vô dụng.
  OWASP xếp Argon2id là lựa chọn đầu cho hệ thống mới; bcrypt vẫn được chấp nhận với work factor ≥ 10 và giới hạn mật khẩu 72 byte – cấu hình
  hiện tại là 12 (xem hạn chế 4.3 về 72 byte).
- **JWT được ký, KHÔNG được mã hoá**: phần nội dung (payload) chỉ là Base64, ai cầm token đọc được `id`, `phone`, `roleCode`, `isActive`. Vì vậy
  không đưa dữ liệu bí mật vào token; token chỉ nằm trong trình duyệt của chính người dùng và đi trên HTTPS.

## 2. Từng loại dữ liệu / kênh được bảo vệ thế nào

| Dữ liệu / kênh | Cách bảo vệ – thuật toán | Chỉ ra ở đâu | Trạng thái |
|---|---|---|---|
| Mật khẩu người dùng | **bcrypt cost 12**, salt 128 bit nằm sẵn trong chuỗi băm `$2a$12$…` (60 ký tự). Dữ liệu demo dùng `$2b$10$` vẫn kiểm tra được vì phiên bản + cost nằm trong chuỗi | `shared/encrypt/Encrypt.java`; cột `account.pw_hashed` | ✅ |
| Mã PIN đổi người (4–6 số) | bcrypt như trên + **khoá 5 phút sau 5 lần sai** | `account.pin_hashed`, `AuthService.switchAccount`, `app.pin.max-attempts`, `app.pin.block-minutes` | ✅ (đếm theo phiên – 4.8) |
| Access token | **JWT ký HMAC-SHA** bằng `Keys.hmacShaKeyFor(JWT_SECRET)`; thư viện jjwt tự chọn HS256/384/512 theo độ dài khoá (khoá 64 ký tự → **HS512**) và **từ chối khoá < 256 bit**; hạn **15 phút**; nằm trong `sessionStorage` của tab, gửi qua `Authorization: Bearer` | `service/auth/JWTService.java`, `shared/constant/Expiration.java`, `frontend/js/api.js` | ✅ |
| Refresh token | `UUID.randomUUID()` (122 bit ngẫu nhiên, không đoán được) lưu **phía server** (Caffeine) 7 ngày, gia hạn trượt; cookie `refresh_token`: **HttpOnly** (JavaScript không đọc được), **Secure** (`COOKIE_SECURE`), **SameSite=Lax**, `Path=/api/auth`; đăng xuất → xoá khỏi server; tài khoản bị khoá → refresh bị từ chối và xoá | `service/auth/AuthService.java` (`issueRefreshToken`, `refresh`, `logout`), `service/cache/CacheService.java` | ✅ (chưa xoay vòng, mất khi khởi động lại – 4.6) |
| Khoá ký JWT | Chỉ lấy từ biến môi trường `JWT_SECRET` (không có giá trị mặc định); triển khai sinh ngẫu nhiên 64 ký tự (`openssl rand -hex 32` / PowerShell `RandomNumberGenerator`) | `application.properties` (`jwt.secret=${JWT_SECRET}`), `deploy/*` | ✅ khi triển khai |
| Phân quyền | Luật ở server theo URL + phương thức: ADMIN `/api/admin/**`; CHỦ: báo cáo, huỷ đơn, kiểm kê, sửa danh mục; CHỦ/NHÂN VIÊN: còn lại `/api/**`; mặc định chặn (`anyRequest().authenticated()`); `JwtAuthFilter` **đọc lại tài khoản từ CSDL ở mỗi yêu cầu** (R10) | `config/SecurityConfig.java`, `middleware/JwtAuthFilter.java` | ✅ |
| Chống giả mạo yêu cầu (CSRF) | **Tắt CSRF token** (R12) vì API xác thực bằng header `Authorization` – trình duyệt không tự gửi header này nên trang lạ không giả được yêu cầu; cookie duy nhất (refresh) có `SameSite=Lax` (không đi kèm POST từ trang khác) và chỉ tới `/api/auth`; `refresh` trả token trong thân phản hồi – trang lạ không đọc được (chính sách cùng nguồn) | `SecurityConfig` (`csrf.disable()`), `AuthService` | ✅ (có lập luận – câu 5.5) |
| Trình duyệt ↔ máy chủ | Cloud: **TLS 1.2/1.3** (Caddy + Let's Encrypt), HSTS 1 năm, chặn đường dẫn Swagger. Máy quán: HTTPS tới Cloudflare + đường hầm mã hoá tới PC + **Access OTP**; trên chính PC: `http://localhost` (không qua mạng) | `deploy/cloud/Caddyfile`, `deploy/HUONG_DAN_APP_VA_TU_XA.md` | ✅ khi triển khai |
| Ứng dụng ↔ MySQL | Connector/J mặc định `sslMode=PREFERRED` → **TLS** với chứng chỉ MySQL tự sinh (đã thử: kết nối cục bộ tới MySQL 8 dùng `TLS_AES_256_GCM_SHA384`), **không xác minh chứng chỉ** – chấp nhận được vì kết nối chỉ trong máy/mạng Docker kín; tách CSDL sang máy khác thì đặt `sslMode=VERIFY_CA` | `spring.datasource.url` trong `application.properties` | ✅ (mức cơ bản) |
| Cổng mạng | MySQL: cloud không khai báo `ports:` + mạng `internal: true`; máy quán `bind-address=127.0.0.1`. Ứng dụng: cloud chỉ Caddy mở 80/443; máy quán `--server.address=127.0.0.1` | `deploy/cloud/docker-compose.yml`, `deploy/windows/qlbh-service.xml` | ✅ khi triển khai |
| Quyền tài khoản MySQL | Ứng dụng dùng `qlbh_app` (chỉ quyền trên `qlbh.*`, không phải root); sao lưu Windows dùng `qlbh_backup` (chỉ đọc) | `docker-compose.yml`, `deploy/windows/tao-user-mysql.sql` | ✅ khi triển khai |
| Dữ liệu nằm trên ổ đĩa | Cloud: Oracle **luôn mã hoá AES-256** block/boot volume. Máy quán: **BitLocker / Device Encryption**. Ứng dụng **không** mã hoá từng cột (tên/SĐT khách đọc được nếu ai có quyền vào CSDL) | `deploy/HUONG_DAN_WINDOWS.md` mục 9 | ✅ cloud / ⚠️ máy quán phải tự bật |
| Bản sao lưu | **age**: X25519 (trao đổi khoá) + **ChaCha20-Poly1305** (mã hoá có xác thực, sửa 1 bit là giải mã báo lỗi); máy chủ chỉ giữ **khoá công khai** | `deploy/cloud/sao-luu.sh`, `deploy/windows/sao-luu.ps1` | ✅ đã chạy thử sao lưu + khôi phục với lược đồ bản refactor |
| Bí mật cấu hình | Không nằm trong Git: đọc từ biến môi trường; `backend/.env` trong `.gitignore`; `.env` trên máy chủ quyền `600`; XML trên máy quán chỉ Administrators + SYSTEM đọc; `Dockerfile.dockerignore` chặn mọi `.env` khỏi image | `backend/.gitignore`, `deploy/*` | ✅ |
| Tài liệu API (Swagger) | Khi lập trình: xem tự do (`permitAll`). Khi triển khai: **tắt** bằng `--springdoc.api-docs.enabled=false --springdoc.swagger-ui.enabled=false` (+ Caddy chặn thêm) | `SecurityConfig`, `deploy/*` | ✅ khi triển khai |
| Lỗi & nhật ký | `APP_ENV=production`: lỗi 500 chỉ trả câu chung; `GlobalExceptionHandler` ghi bảng `error_log` (mã `E-XXXXXX`, người dùng, đường dẫn, stack trace) cho trang **Nhật ký lỗi** của ADMIN; log có UserId/Phone/TraceId/IP | `middleware/GlobalExceptionHandler.java`, `shared/controller/BaseController.java` | ✅ (IP lấy từ header `X-Forwarded-For` – 4.12) |
| (21/12/2026) Ảnh sản phẩm tải lên | Chỉ CHỦ gửi được; nhận dạng **JPG/PNG/WEBP bằng chữ ký đầu file** (không tin tên / Content-Type), **chặn SVG** (có thể chứa script); ≤ 1 MB (+ giới hạn multipart 2 MB, CSDL `CHECK`); trả về đúng Content-Type đã kiểm tra; xem ảnh phải có token (không có đường dẫn công khai), `Cache-Control: private` | `ProductImageService`, `CatalogController`, `V0005__create_product_image.sql`, `application.properties` | ✅ |
| Dữ liệu cá nhân của khách | Tên/SĐT trong đơn **không bắt buộc**; chỉ người đăng nhập mới xem; không chia sẻ ra ngoài | `sales_order.customer_name/phone`, `CreateOrderRequest` | ✅ (giỏ nháp trên máy – 4.9) |

## 3. Đối chiếu OWASP Top 10:2025

| Hạng mục | Đã làm | Còn thiếu |
|---|---|---|
| **A01** Broken Access Control | Phân quyền **ở server** theo URL + phương thức; mặc định chặn; đọc lại tài khoản mỗi yêu cầu → khoá/đổi vai trò hiệu lực ngay | – |
| **A02** Security Misconfiguration | Không có tài khoản mặc định: CSDL trống mà thiếu `APP_ADMIN_PHONE/PASSWORD` thì ứng dụng **dừng**; bí mật qua biến môi trường (không mặc định cho `JWT_SECRET`, `PORT`, `APP_ENV`); triển khai tắt Swagger + show-sql, bật `APP_ENV=production`; header bảo mật của Spring Security + HSTS/Referrer-Policy/Permissions-Policy ở Caddy | Chưa có Content-Security-Policy (4.5); cấu hình lập trình đang mở Swagger + in SQL (chỉ an toàn khi dùng đúng tham số triển khai – 4.15) |
| **A03** Software Supply Chain Failures | Thư viện quản lý bằng Maven, phiên bản theo Spring Boot BOM; thư viện CDN ghi rõ phiên bản (Bootstrap 5.3.3, Bootstrap Icons 1.11.3, Chart.js 4.4.4) | CDN **không có SRI** (4.4); Spring Boot 4.0 hết hỗ trợ OSS 31/12/2026 (4.13) |
| **A04** Cryptographic Failures | bcrypt 12; JWT HS512 với khoá ngẫu nhiên; TLS; ổ đĩa mã hoá; age cho bản sao lưu | (Máy quán + Tunnel: Cloudflare giải mã TLS ở giữa – đánh đổi có chủ đích, `HUONG_DAN_APP_VA_TU_XA.md` 7.2) |
| **A05** Injection | 13 truy vấn `@Query` (JPQL và SQL thuần) đều là **chuỗi hằng lúc biên dịch** + **tham số đặt tên** (`:from`, `:to`, `:productId`…); không có truy vấn ghép chuỗi (không dùng `EntityManager`/`JdbcTemplate`); Bean Validation cho đầu vào; giao diện dùng `esc()` (`ui.js`, đổi `& < > " '` thành thực thể HTML) trước khi chèn `innerHTML` | – |
| **A06** Insecure Design | Bất biến nghiệp vụ (`design/NGHIEP_VU.md`), giao dịch (transaction) cho thao tác nhiều bảng | – |
| **A07** Authentication Failures | bcrypt; sai SĐT hay sai mật khẩu đều cùng một câu báo; token ngắn hạn + thu hồi được; khoá PIN sau 5 lần sai | **Chưa giới hạn đăng nhập sai** (4.1); mật khẩu tối thiểu 6 (4.2); lỗi 72 byte (4.3); thời gian phản hồi lộ SĐT có tài khoản (4.7); chưa có xác thực 2 lớp (4.14) |
| **A08** Software or Data Integrity Failures | Flyway kiểm tra checksum migration; chữ ký JWT; bản sao lưu kiểm tra dòng "Dump completed" + mã hoá có xác thực | CDN không SRI (4.4) |
| **A09** Security Logging & Alerting Failures | Bảng `error_log` + trang Nhật ký lỗi; nhật ký truy cập Caddy; giám sát uptime | Chưa ghi/cảnh báo đăng nhập sai liên tiếp (4.1) |
| **A10** Mishandling of Exceptional Conditions | `GlobalExceptionHandler`: lỗi nghiệp vụ trả thông báo tiếng Việt; lỗi bất ngờ trả mã `E-XXXXXX`, **không lộ stack trace**; đường dẫn không tồn tại trả 404 (không ghi nhầm thành lỗi hệ thống) | – |

## 4. Hạn chế đã biết và kế hoạch (theo thứ tự ưu tiên)

1. **Chưa giới hạn số lần đăng nhập sai** → có thể dò mật khẩu (mỗi lần thử tốn ~0,2–0,3 giây vì bcrypt 12). Kế hoạch: đếm số lần sai theo SĐT + IP
   trong `CacheService` (Caffeine – đã có sẵn), khoá 15 phút sau 5–10 lần sai, ghi nhật ký. Trong lúc chờ: Cách 1 có Cloudflare Access chặn phía trước;
   Cách 2 bắt buộc mật khẩu dài.
2. **Mật khẩu tối thiểu 6 ký tự** (`@Size(min = 6, max = 100)` ở `CreateAccountRequest`, `ResetPasswordRequest`, `ChangePasswordRequest`) là yếu.
   NIST SP 800-63B-4 (7/2025) yêu cầu tối thiểu **15 ký tự** khi mật khẩu là yếu tố duy nhất (8 nếu có xác thực đa yếu tố). Kế hoạch: nâng lên 12–15,
   chặn mật khẩu phổ biến; trong lúc chờ – quy định khi bàn giao: mỗi người đặt ≥ 12 ký tự.
3. **Lỗi 72 byte của bcrypt (chưa sửa code):** từ bản vá CVE-2025-22228, Spring Security **từ chối** băm mật khẩu dài hơn 72 byte (ném
   `IllegalArgumentException`). Ứng dụng cho phép tới 100 **ký tự** → đặt/đổi mật khẩu 73–100 ký tự (hoặc ngắn hơn nhưng nhiều chữ có dấu – mỗi chữ có dấu
   chiếm 2–3 byte UTF-8) sẽ gây lỗi 500 và một dòng Nhật ký lỗi. Sửa: kiểm tra **số byte UTF-8 ≤ 72** (validator riêng) hoặc `max = 64` + khuyên dùng chữ không dấu.
4. **Thư viện giao diện tải từ CDN không có SRI** (`cdn.jsdelivr.net`, Google Fonts). Nếu CDN bị chiếm, mã độc chạy trong trang và đọc được access token
   trong `sessionStorage`. Kế hoạch tốt nhất: **chép các file vào `frontend/assets/vendor/`** (đường dẫn `/assets/**` đã `permitAll`) – giải quyết cả bảo mật
   lẫn chạy offline; tối thiểu thì thêm `integrity="sha384-…" crossorigin="anonymous"`.
5. **Chưa có Content-Security-Policy**: còn `onclick="…"` viết thẳng trong HTML do JS sinh (ví dụ nút đóng thông báo trong `sale.js`) – phải bỏ trước khi bật CSP chặt.
6. **Refresh token chưa xoay vòng và chỉ nằm trong bộ nhớ**: cookie bị đánh cắp dùng được tới khi đăng xuất/khoá tài khoản (gia hạn trượt 7 ngày);
   khởi động lại ứng dụng = mọi người phải đăng nhập lại (đồng thời là cách "đá tất cả ra" khi cần). Kế hoạch: mỗi lần refresh cấp token mới, huỷ token cũ,
   phát hiện token cũ bị dùng lại; lưu mã băm refresh token trong CSDL để sống qua khởi động lại; thêm "đăng xuất mọi thiết bị" theo tài khoản.
7. **Thời gian phản hồi khác nhau**: SĐT không có tài khoản → trả lỗi ngay; có tài khoản → mất thêm thời gian bcrypt. Kẻ dò có thể đoán SĐT nào có tài khoản
   (câu báo lỗi thì giống nhau). Kế hoạch: khi không thấy tài khoản vẫn chạy `Encrypt.matches` với một chuỗi băm giả. Mức rủi ro thấp.
8. **Khoá PIN tính theo phiên** (refresh token): người đã đăng nhập có thể đăng nhập lại để có thêm lượt thử (nhưng phải biết mật khẩu). Kế hoạch: đếm theo
   **tài khoản đích**.
9. **Giỏ hàng nháp lưu `localStorage`** (`sale.js`, khoá `qlbh_sale_draft_v1`) gồm cả **tên/SĐT khách**; xoá khi lưu đơn/xoá giỏ nhưng **không xoá khi đăng xuất**.
   Kế hoạch: xoá trong `Api.logout()` hoặc chuyển sang `sessionStorage`.
10. **Không mã hoá từng cột** (tên/SĐT khách): dựa vào mã hoá ổ đĩa + không mở cổng CSDL + bản sao lưu mã hoá. Nếu cần mức cao hơn: mã hoá cột SĐT bằng
    AES-GCM (JPA `AttributeConverter`) – đánh đổi: không tìm theo SĐT bằng SQL thường được.
11. **Payload JWT có số điện thoại** (đọc được vì JWT chỉ ký): chấp nhận được (token chỉ ở trình duyệt của chính người dùng); không thêm dữ liệu nhạy cảm vào claim.
12. **IP trong log lấy từ header `X-Forwarded-For`** (`BaseController`) – người dùng tự đặt header được nên chỉ để tham khảo. Sau proxy tin cậy nên dùng
    `request.getRemoteAddr()` (đã bật `server.forward-headers-strategy=native` trong cấu hình triển khai) hoặc `CF-Connecting-IP` khi qua Cloudflare.
13. **Phiên bản phần mềm:** Spring Boot **4.0.10** – nhánh 4.0 (cùng Spring Security 7.0) **hết hỗ trợ mã nguồn mở ngày 31/12/2026**. Nhánh 4.1 được hỗ trợ tới
    31/7/2027; **4.2.0 phát hành 19/11/2026** (hỗ trợ Java tới 26). Kế hoạch: nâng `pom.xml` lên bản 4.2.x mới nhất (hoặc 4.1.x), kiểm tra springdoc tương thích,
    chạy `.\mvnw.cmd test` (44 ca). MySQL: bản triển khai dùng **8.4 LTS** (8.0 đã EOL 4/2026).
14. **Chưa có xác thực 2 lớp** (TOTP) cho ADMIN/CHỦ. Cách 1 có Access OTP cho truy cập từ xa – chưa phải 2 lớp ngay trong ứng dụng.
15. **Cấu hình lập trình đang mở Swagger và in SQL** (`application.properties`): an toàn khi triển khai đúng tham số trong `deploy/`. Tốt hơn: mặc định tắt trong
    `application.properties`, chỉ bật ở profile `dev`.

## 5. Câu hỏi phản biện hay gặp

**5.1. "Hacker lấy được nguyên file CSDL thì sao?"** – Mật khẩu/PIN chỉ có chuỗi băm bcrypt cost 12, không giải ngược được; muốn dò phải thử từng mật khẩu,
mỗi lần tốn công như máy chủ, nên mật khẩu dài là an toàn. Tên/SĐT khách và số liệu bán hàng thì đọc được – vì vậy em chặn từ ngoài vào: cổng MySQL
không mở, tài khoản ứng dụng chỉ có quyền trên đúng CSDL, ổ đĩa mã hoá, file sao lưu mã hoá bằng age. Khoá ký JWT **không** nằm trong CSDL.

**5.2. "JWT có mã hoá không? Khác session chỗ nào?"** – JWT của em **được ký, không mã hoá**: ai cầm token đọc được nội dung (id, SĐT, vai trò) nhưng
**không sửa được** – sửa một ký tự là chữ ký HMAC-SHA-512 sai, server trả 401. Session lưu trạng thái đăng nhập ở server và gửi mã phiên qua cookie; JWT tự
mang thông tin nên server không cần tra phiên cho mỗi yêu cầu – nhưng em vẫn đọc lại tài khoản từ CSDL ở mỗi yêu cầu để khoá tài khoản có hiệu lực ngay.

**5.3. "JWT không thu hồi được thì đăng xuất/khoá tài khoản thế nào?"** – Access token chỉ sống **15 phút**; refresh token (để xin access token mới) lưu
**phía server** nên đăng xuất là xoá nó; khoá tài khoản thì (a) `JwtAuthFilter` thấy tài khoản bị khoá ngay ở yêu cầu kế tiếp, (b) refresh bị từ chối và
phiên bị huỷ. Khởi động lại ứng dụng thì mọi refresh token mất (mọi người đăng nhập lại).

**5.4. "Token để trong sessionStorage, XSS thì sao?"** – Đúng là mã độc chạy được trong trang thì đọc được access token. Em giảm rủi ro bằng: escape mọi dữ liệu
trước khi hiển thị (`esc()`), access token chỉ sống 15 phút và mất khi đóng tab, refresh token nằm trong cookie **HttpOnly** (JavaScript không đọc được).
Phần còn thiếu là SRI/CSP cho thư viện CDN (4.4, 4.5).

**5.5. "Sao lại tắt CSRF?"** – CSRF lợi dụng việc **trình duyệt tự gửi cookie**. API của em xác thực bằng header `Authorization` – trình duyệt không tự gửi,
trang lạ cũng không đọc được token để gắn vào. Cookie duy nhất là refresh token: `SameSite=Lax` (không đi kèm yêu cầu POST từ trang khác), chỉ gửi tới
`/api/auth`, và kết quả refresh nằm trong phản hồi mà trang lạ không đọc được. Đây là cấu hình chuẩn cho API dùng token (quyết định R12 trong `REFACTOR.md`).

**5.6. "HTTPS mã hoá thế nào?"** – Khi kết nối, máy chủ gửi chứng chỉ do tổ chức cấp chứng chỉ (Let's Encrypt hoặc Cloudflare) ký; trình duyệt kiểm tra chứng chỉ
đúng tên miền; hai bên trao đổi khoá (ECDHE) để tạo **khoá phiên** đối xứng, rồi mã hoá dữ liệu bằng thuật toán AEAD (AES-GCM hoặc ChaCha20-Poly1305) của
TLS 1.2/1.3. HSTS buộc trình duyệt lần sau chỉ dùng HTTPS.

**5.7. "Salt là gì? Lưu ở đâu?"** – Chuỗi ngẫu nhiên sinh riêng cho mỗi lần băm, trộn vào mật khẩu trước khi băm; nằm ngay trong chuỗi bcrypt (22 ký tự sau `$12$`),
không cần giữ bí mật. Tác dụng: cùng mật khẩu → khác chuỗi băm; bảng tra sẵn vô dụng.

**5.8. "SQL injection / XSS?"** – SQL: không nối chuỗi, mọi giá trị người dùng đi qua tham số `:ten` của JPA → MySQL coi là dữ liệu, không phải lệnh.
XSS: dữ liệu (tên sản phẩm, ghi chú, tên khách…) được `esc()` đổi `< > & " '` thành thực thể HTML trước khi hiển thị.

**5.9. "Ẩn nút trên giao diện có phải phân quyền không?"** – Không, chỉ là trải nghiệm. Phân quyền thật nằm ở `SecurityConfig` phía server: nhân viên gọi thẳng
API báo cáo vẫn bị trả 403.

**5.10. "Nhân viên nghỉ việc / mất điện thoại đang đăng nhập?"** – ADMIN khoá tài khoản → yêu cầu kế tiếp từ điện thoại đó bị từ chối ngay, refresh token bị huỷ.
Cài ở máy quán thì còn xoá email khỏi Cloudflare Access và thu hồi phiên Access. Người còn làm thì ADMIN đặt lại mật khẩu + PIN.

**5.11. "Dữ liệu khách hàng có phải tuân thủ luật không?"** – Từ 1/1/2026 có **Luật Bảo vệ dữ liệu cá nhân số 91/2025/QH15** và Nghị định 356/2025/NĐ-CP.
Tên + SĐT khách là dữ liệu cá nhân. Hệ thống làm theo các nguyên tắc cơ bản: chỉ thu thập khi cần (không bắt buộc nhập), chỉ người có tài khoản mới xem,
không chuyển cho bên thứ ba, có biện pháp bảo vệ kỹ thuật ở trên (lưu ý: dùng Cloudflare Tunnel thì Cloudflare là bên chuyển tiếp dữ liệu). Nghị định 356
có điều khoản ân hạn/miễn một số nghĩa vụ cho doanh nghiệp nhỏ, siêu nhỏ và hộ kinh doanh (Điều 41) – em chưa phân tích chi tiết nghĩa vụ cụ thể.

**5.12. "Mất máy chủ / hỏng PC thì sao?"** – Sao lưu mỗi đêm (mysqldump nhất quán, không khoá bảng) → mã hoá → giữ trên máy + bản ngoài máy; đã **khôi phục thử**
thành công với lược đồ bản refactor (so số dòng 12 bảng khớp, ví dụ 145 đơn / 313 dòng hàng của dữ liệu demo); dựng lại máy mới bằng cùng file cấu hình.

**5.13. "Lộ khoá JWT thì sao?"** – Người có khoá tự ký được token với vai trò bất kỳ → nghiêm trọng. Vì vậy khoá chỉ nằm trong biến môi trường (file `.env`
quyền 600 / XML chỉ admin đọc), không trong Git, không trong image. Nghi lộ: tạo khoá mới → khởi động lại → mọi token cũ vô hiệu.

## 6. Nguồn
- OWASP Top 10:2025 – https://top10.owasp.org/2025/
- OWASP Password Storage Cheat Sheet – https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html
- NIST SP 800-63B-4 (7/2025) – https://pages.nist.gov/800-63-4/sp800-63b/authenticators
- Spring Security CVE-2025-22228 (bcrypt > 72 byte) – https://spring.io/security/cve-2025-22228
- Spring Boot 4.2.0 (phát hành 19/11/2026) – https://endoflife.ai/spring-boot/4.2 ; lịch hỗ trợ 4.0/4.1 – https://www.danvega.dev/blog/spring-boot-end-of-life
- springdoc – thuộc tính tắt Swagger – https://springdoc.org/properties.html
- MySQL Connector/J – thuộc tính bảo mật (`sslMode`) – https://dev.mysql.com/doc/connector-j/en/connector-j-connp-props-security.html
- MySQL 8.4 – tự sinh chứng chỉ SSL/RSA – https://dev.mysql.com/doc/refman/8.4/en/creating-ssl-rsa-files-using-mysql.html
- Oracle – Block Volume Encryption (AES-256) – https://docs.oracle.com/en-us/iaas/Content/Block/Concepts/blockvolumeencryption.htm
- Microsoft – Device Encryption / BitLocker – https://support.microsoft.com/help/4502379
- Cloudflare – Private web application (Tunnel + Access) – https://developers.cloudflare.com/cloudflare-one/setup/secure-private-apps/private-web-app
- age – định dạng mã hoá (X25519, ChaCha20-Poly1305) – https://age-encryption.org/v1
- Luật Bảo vệ dữ liệu cá nhân 91/2025/QH15 và Nghị định 356/2025/NĐ-CP – https://www.vcci.com.vn/tin-tuc/luat-bao-ve-du-lieu-ca-nhan-luu-y-ve-hanh-lang-phap-ly-moi-cho-doanh-nghiep

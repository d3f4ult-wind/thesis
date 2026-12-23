# REFACTOR – Nhật ký & kế hoạch chuyển dự án QLBH sang bộ khung `E:\thesis`

> **ĐỌC FILE NÀY ĐẦU TIÊN** nếu bạn (người hoặc AI) tiếp tục công việc refactor.
> File này vừa là **kế hoạch**, vừa là **file ghi tiến độ**, vừa là **sổ quyết định** của đợt refactor.
> Mỗi phiên làm việc: (1) đọc mục 1–2 để biết đang ở đâu, (2) làm tiếp việc ở mục 9, (3) **cập nhật mục 2 và mục 10 trước khi dừng**.

- **Nguồn (code cũ, KHÔNG sửa):** `E:\DoAnTotNghiepWeb` – commit `88eeccc` ("some report"), Spring Boot 3.5 + MySQL, chạy tốt, 35/35 unit test xanh.
- **Đích (code mới):** `E:\thesis` – bộ khung của SV: Spring Boot **4.0.10**, Java **25**, PostgreSQL 16 trong bộ khung gốc (**dự án giữ MySQL 8 như bản gốc** – R04), **JWT**, Caffeine cache, springdoc (Swagger), chia thư mục **theo tầng** (controller / service / repository / entity / dto).
- **Đặc tả nghiệp vụ (bất biến, phải giữ nguyên):** `design/NGHIEP_VU.md` (bản sao của `E:\DoAnTotNghiepWeb\docs\NGHIEP_VU.md`). Quyết định thiết kế gốc D01–D23: `design/decisions.md`.
- **Nguyên tắc:** nghiệp vụ **không đổi**; bám sát bộ khung (quy ước đặt tên, cấu trúc thư mục, cách trả lỗi, cách đăng nhập); chỉ thêm / bớt file khi thật sự cần.

---

## Mục lục
1. [Tóm tắt trạng thái](#1-tóm-tắt-trạng-thái)
2. [Bảng tiến độ chi tiết](#2-bảng-tiến-độ-chi-tiết)
3. [Bộ khung có gì (trước khi refactor)](#3-bộ-khung-có-gì-trước-khi-refactor)
4. [Ánh xạ file cũ → file mới](#4-ánh-xạ-file-cũ--file-mới)
5. [Quyết định refactor R01–R23](#5-quyết-định-refactor-r01r23)
6. [Thay đổi hợp đồng API (frontend cần biết)](#6-thay-đổi-hợp-đồng-api-frontend-cần-biết)
7. [Cách chạy](#7-cách-chạy)
8. [Cách kiểm chứng sau refactor](#8-cách-kiểm-chứng-sau-refactor)
9. [VIỆC TIẾP THEO (làm theo thứ tự)](#9-việc-tiếp-theo-làm-theo-thứ-tự)
10. [Nhật ký các phiên làm việc](#10-nhật-ký-các-phiên-làm-việc)

---

## 1. Tóm tắt trạng thái

| Hạng mục | Trạng thái |
|---|---|
| Kế hoạch + quyết định (file này) | ✅ |
| CSDL **MySQL 8** (migration + demo) | ✅ chạy thật trên MySQL 8.0.46 (phiên 3 – đổi lại từ PostgreSQL theo yêu cầu SV) |
| Backend (Java) | ✅ biên dịch + chạy được: SV chạy test 11/12 và **demo với GVHD thành công 19/12/2026** (theo lời SV) |
| Unit test | ✅ SV chạy `mvnw test` 11/12/2026 05:33: **39 ca / 9 lớp – 0 thất bại, 0 lỗi** (`backend/target/surefire-reports`; 35 ca cũ + 3 ca JWT + 1 ca khởi động `BackendApplicationTests`) · **22/12: 44 ca / 10 lớp** = 39 ca đã chạy 11/12 + 5 ca `ProductImageServiceTest` mới (`ReportServiceTest` có 10 ca; một dòng chứa chữ "@Test" trong lớp này chỉ là chú thích) – **chưa chạy lại**, SV cần `.\mvnw.cmd test` |
| Frontend | ✅ chạy thật trong buổi demo 19/12; 19/12 thêm manifest + biểu tượng PWA (`frontend/assets/`) – chưa thử cài trên điện thoại thật |
| **Biên dịch** | ✅ IDE trên máy SV (VS Code Java, trình biên dịch JDT) tự biên dịch lại toàn bộ sau mỗi lần Claude chép file: đủ 124 file `.class` của 111 lớp chính + 9 lớp test trong `backend/target`, **không lớp nào chứa "Unresolved compilation"** (dấu hiệu lỗi biên dịch của JDT) – kiểm tra lúc 06:00 và 06:07 sáng 07/12 (giờ VN). |
| **Chạy test / chạy ứng dụng (`mvnw test`)** | ✅ SV chạy trên máy mình (như trên). Máy của Claude vẫn **không** tải được thư viện Maven → mọi sửa Java sau này SV phải tự chạy `.\mvnw.cmd test`. Còn **1 lỗi nhỏ** trong Nhật ký lỗi của ADMIN – SV sẽ gửi (mục 9, rà soát 19/12). |
| Triển khai (`deploy/`) | 🟡 19/12: 2 cách (máy quán Windows / cloud Oracle) + app điện thoại (PWA) + truy cập từ xa (Cloudflare Tunnel + Access); đã kiểm tra cú pháp + chạy thật sao lưu/khôi phục với lược đồ này; **chưa build image / chưa chạy trên máy thật** · 21/12: sao lưu kèm ảnh (`--hex-blob`), biến `APP_SHOP_*`, bảng chi phí 1 năm / 3 năm (artifact Sheet) |
| Bảo mật | ✅ trả lời GVHD + hạn chế + kế hoạch: `design/BAO_MAT.md` (19/12) |
| Góp ý của chủ cửa hàng sau demo (21/12) | 🟡 code xong: ảnh sản phẩm (V0005), in hoá đơn A4 / A5 / giấy cuộn, che giá nhập, ô tiền tự chấm + đọc bằng chữ (D24–D26, mục 2 dòng 19–22). Đã thử trên MySQL 8.0 + node + Chrome in PDF; **chưa biên dịch / chạy test trên máy SV, chưa in trên máy in thật** |
| Nhật ký lỗi ADMIN (E-4GHWRW, E-S52CTC, E-6JDVV9, E-ZVA6A8, E-4V74SD – 12/12) | ✅ không phải lỗi code: `NoClassDefFoundError …ReportService$1` vì IDE (trình biên dịch JDT) biên dịch lại `target/classes` trong lúc app chạy bằng `mvnw` vẫn đang chạy (javac sinh lớp phụ `ReportService$1` cho `switch` theo enum, JDT thì không → file `$1` bị xoá). Khởi động lại là hết; bản JAR triển khai không bị. Đánh dấu "Đã xử lý" 5 dòng đó |
| Báo cáo LaTeX | 🟡 **22/12: đã sửa theo code `E:\thesis` + các góp ý sau demo** (109 trang, pdflatex + bibtex trên TeX Live không lỗi, không "??"); hình vẽ lại, mã nguồn hình ở `design/diagram/` (draw.io / Mermaid / PlantUML). Còn 39 ô `\kq` ("…") chờ kết quả SV tự chạy, 14 `TODO(SV)`, 10 ảnh chụp màn hình (`HUONG_DAN_HINH.md`) |

Ký hiệu: ✅ xong & đã kiểm tra · 🟡 xong nhưng chưa biên dịch / chưa chạy thử · ⏳ đang làm · ⬜ chưa làm · ❌ chặn.

## 2. Bảng tiến độ chi tiết

> Cập nhật bảng này sau mỗi bước. "Kiểm tra" ghi rõ đã kiểm tra bằng cách nào.
> **19/12/2026:** các dòng 🟡 3–14 đã được kiểm chứng bằng chạy thật trên máy SV (`mvnw test` 39/39 ngày 11/12 + demo với GVHD 19/12); giữ ký hiệu cũ để thấy lịch sử.

| # | Phần | Trạng thái | Kiểm tra | Ghi chú |
|---|---|---|---|---|
| 0 | `REFACTOR.md`, `design/NGHIEP_VU.md`, `design/decisions.md` | ✅ | – | |
| 1 | `db/migration` V0001–V0004 (MySQL) | ✅ | Chạy thật trên MySQL 8.0.46 (database `qlbh_thesis`) | V0001 bảng `account` của bộ khung dịch sang MySQL; V0002 = V1 gốc bỏ `app_user`/`app_setting`; V0003 mở rộng `account`; V0004 = V3 gốc (`error_log`) |
| 2 | `db/demo` V0900–V0902 (profile demo) | ✅ | Chạy thật trên MySQL 8.0.46 (database `qlbh_thesis_demo`): 47 SP, 145 đơn (2 huỷ), 5 tài khoản đúng người bán; INV-03 = 0 dòng lệch; bcrypt mật khẩu/PIN khớp | V0900/V0901 = V900/V901 gốc chép nguyên; V0902 viết cho bảng `account` |
| 3 | `pom.xml`, `application*.properties`, `.env.example`, `docker-compose.yaml` | 🟡 | Đọc lại thủ công | +`poi-ooxml`; driver + Flyway của MySQL; `ddl-auto=none`; `jwt.cookie-secure`; `app.*`; profile demo = database `<tên>_demo` |
| 4 | shared/* (ApiException, Limits, FieldLabels, Money, ErrorMessage, CacheKey) | 🟡 | `javac` parse | `ApiException` kế thừa `ResponseStatusException`; `Limits` thêm `PIN_REGEX`, `LOGIN_PHONE_REGEX` |
| 5 | middleware (GlobalExceptionHandler, JwtAuthFilter) + BaseController | 🟡 | `javac` parse | xem R10, R13 |
| 6 | auth + account (JWT, refresh, PIN, quản lý tài khoản) | 🟡 | `javac` parse | xem R08, R09, R11 |
| 7 | seller | 🟡 | `javac` parse | chuyển bằng script, không đổi logic |
| 8 | catalog | 🟡 | `javac` parse | chuyển bằng script, không đổi logic (tìm không dấu nhờ collation MySQL như bản gốc) |
| 9 | inventory | 🟡 | `javac` parse | chuyển bằng script, không đổi logic |
| 10 | order (sales) | 🟡 | `javac` parse | chuyển bằng script, không đổi logic |
| 11 | report + Excel | 🟡 | `javac` parse | chuyển bằng script, không đổi logic |
| 12 | errorlog | 🟡 | `javac` parse | tên người dùng ghi vào nhật ký = SĐT (`UserHeader.getName()`) |
| 13 | unit test | 🟡 | `javac` parse | 6 lớp chuyển bằng script (`tools` – xem R23); `AccountServiceTest`, `AuthServiceTest` viết lại theo API mới |
| 14 | frontend | 🟡 | `node --check` mọi file JS (kể cả script trong `login.html`) | sửa `js/api.js`, `login.html`, `js/layout.js`, `js/ui.js`, `js/admin.js`, `admin.html`, chú thích `index.html` |
| 15 | `deploy/` (Cách 1 Windows, Cách 2 cloud, app + truy cập từ xa) | 🟡 | `docker compose config`, `caddy validate`, kiểm tra `.dockerignore` (không lọt `.env`), XML hợp lệ, `shellcheck`; sao lưu + khôi phục thử/thật chạy thật trên MySQL 8.0.46 với V0001–V0004 + demo | Chưa build image (môi trường của Claude không kéo được image/thư viện), chưa chạy trên Windows/Oracle thật |
| 16 | PWA: `frontend/assets/manifest.json` + 4 biểu tượng, thẻ manifest trong 7 trang | 🟡 | JSON hợp lệ; kích thước biểu tượng; vùng an toàn của biểu tượng maskable | `/assets/**` đã `permitAll` nên không sửa `SecurityConfig`; cố ý không có service worker; chưa thử trên điện thoại |
| 17 | `report_latex/` | 🟡 | 42 file chép nguyên, SHA-256 khớp bản gốc | Nội dung mô tả code gốc (phiên/CSRF, Spring Boot 3.5.6, `app_user`, 35 ca test) – mục 9 → **22/12: đã sửa, xem dòng 24** |
| 18 | `design/BAO_MAT.md` | ✅ | Đối chiếu code: `Encrypt`, `JWTService`, `AuthService`, `SecurityConfig`, repository, `ui.js`, `sale.js` | |
| 19 | Ảnh sản phẩm: `V0005__create_product_image.sql`, `ProductImage`, `ProductImageRepository`, `ProductImageService`, 3 API `GET/POST/DELETE /api/products/{id}/image` trong `CatalogController`, `ProductResponse.imageVersion`, mã lỗi ảnh trong `GlobalExceptionHandler` | 🟡 | V0005 chạy thật trên MySQL 8.0 (CHECK loại ảnh / dung lượng, xoá sản phẩm thì ảnh xoá theo); `javac` parse; 5 ca `ProductImageServiceTest` viết mới – **chưa chạy** | D24. Không sửa bảng / truy vấn cũ |
| 20 | `ShopController` (`GET /api/shop`), `AppProperties.Shop` thêm SĐT + mô tả, biến `APP_SHOP_*` (`application.properties`, `.env.example`) | 🟡 | `javac` parse; sửa 2 lớp test theo constructor mới | D25. Không ghi cứng tên / địa chỉ / SĐT quán thật vào code |
| 21 | Frontend: `invoice.html` + `js/invoice.js` + `css/invoice.css` (A4, A5 dọc / ngang, giấy cuộn 80 / 58 mm, khổ tự đặt; tự kẻ dòng trống cho vừa 1 trang, nhớ khổ giấy + cỡ chữ), nút In ở màn bán hàng + đơn hàng; ảnh sản phẩm (thu nhỏ trên trình duyệt trước khi gửi, ảnh nhỏ + phóng to); che giá nhập (bấm Hiện, tự ẩn sau 30 giây); ô tiền tự chấm hàng nghìn + dòng "bằng chữ" (`ui.js`) | 🟡 | `node --check`; chạy `moneyToWords` / `formatMoneyInput` bằng node (80000 → "Tám mươi nghìn đồng"…); in PDF bằng Chrome không giao diện với máy chủ giả (A5 32 món → 2 trang, lặp tiêu đề bảng) | D25, D26. Chưa thử trên máy in thật |
| 22 | `deploy/`: sao lưu có ảnh (`mysqldump --hex-blob`) ở `sao-luu.sh` / `sao-luu.ps1`; `APP_SHOP_*` trong `cloud/.env.example`, `docker-compose.yml`, `qlbh-service.xml`; hướng dẫn | 🟡 | Sao lưu + khôi phục cơ sở dữ liệu có ảnh trên MySQL 8.0: SHA-256 từng ảnh trùng | |
| 23 | `design/NGHIEP_VU.md` (GY-1…GY-5, mục 6.23–6.24, hồi quy R17–R20), `decisions.md` (D24–D26), `frontendInstruction.md`, `BAO_MAT.md` | ✅ | Đối chiếu code | |
| 24 | `report_latex/` (chương 1–6, tóm tắt, phụ lục, `.bib`, từ viết tắt, `HUONG_DAN_HINH.md`, 26 hình) + `design/diagram/` (`usecase.drawio` 6 trang, `usecase/*.mmd` + `*.puml`, `report/*`, `sequence/*`, `erd.mmd`, `scripts/gen_usecase.py`, `README.md`) | 🟡 | Biên dịch pdflatex + bibtex (TeX Live): 109 trang, không lỗi, không "??"; quyền trên biểu đồ use case đối chiếu `SecurityConfig` + giao diện; mọi `.mmd` qua Mermaid CLI, mọi `.puml` qua PlantUML; ghi về máy kiểm SHA-256 (ảnh PNG chỉ thêm khối siêu dữ liệu C2PA do công cụ chép file, dữ liệu ảnh trùng) | Còn ô `\kq`, `TODO(SV)`, ảnh chụp màn hình |

## 3. Bộ khung có gì (trước khi refactor)

Commit `ab30326` của `E:\thesis` (đọc ngày 07/12/2026):

```
backend/
  pom.xml                       Spring Boot 4.0.10, Java 25, JPA, Flyway(+postgresql), Validation, WebMVC,
                                springdoc 3.0.3, PostgreSQL, Lombok, jjwt 0.12.6, Caffeine, Security
  docker-compose.yaml           postgres:16-alpine + minio
  (Sau refactor: PostgreSQL → MySQL 8 ở pom.xml, application.properties, docker-compose.yaml, V0001 – xem R04.)
  .env.example                  (trống)
  src/main/resources/application.properties   đọc .env; ddl-auto=update; jwt.secret; cookie.secure
  src/main/resources/db/migration/V0001__create_account_table.sql   bảng account (UUID, phone, pw_hashed, role_code '^[01]+$', is_active)
  src/main/java/com/thesis/backend/
    BackendApplication.java
    config/SecurityConfig.java              stateless, tắt CSRF/formLogin/httpBasic, permit /api/auth/**, swagger
    controller/AuthController.java          POST /auth/login
    dto/auth/request/LoginRequest.java      {phone, password}
    dto/auth/response/LoginResponse.java    {access_token}
    entity/account/Account.java
    middleware/GlobalExceptionHandler.java  @RestControllerAdvice -> BaseController.handleException
    repository/account/AccountRepository.java
    service/auth/AuthService.java           login: kiểm tra SĐT + mật khẩu -> access token + refresh token (cookie HttpOnly, lưu cache)
    service/auth/JWTService.java            sinh / giải mã JWT (claim id, phone, roleCode, isActive), access 15 phút
    service/cache/CacheService.java         cache Caffeine có TTL theo từng khoá
    shared/constant/{CacheKey, ErrorMessage, Expiration}.java
    shared/controller/{BaseController, UserHeader}.java   BaseController.handleException -> ProblemDetail + traceId
    shared/encrypt/Encrypt.java             BCrypt(12), Base64
  src/test/.../BackendApplicationTests.java contextLoads
design/   (trống)    frontend/   (trống)
```

**Lỗi nhỏ có sẵn trong bộ khung (đã sửa khi refactor, xem R08):**
1. `AuthController` map `/auth` nhưng `SecurityConfig` chỉ mở `/api/auth/**` → gọi `/auth/login` bị 403. Đã thống nhất về `/api/auth`.
2. `AuthService` đọc `${jwt.cookie-secure}` nhưng `application.properties` khai báo `cookie.secure` → đã đổi tên thuộc tính thành `jwt.cookie-secure`.
3. Chưa có bộ lọc đọc JWT → `anyRequest().authenticated()` chặn mọi API. Đã thêm `middleware/JwtAuthFilter`.

## 4. Ánh xạ file cũ → file mới

Gốc cũ: `app/src/main/java/vn/edu/hust/qlbh/` · Gốc mới: `backend/src/main/java/com/thesis/backend/`.
Cách chuyển: **(S)** = chuyển bằng script (đổi package/import, giữ nguyên chú thích) rồi sửa tay chỗ khác nền tảng; **(V)** = viết lại; **(X)** = bỏ.

| Cũ | Mới | Cách |
|---|---|---|
| `QlbhApplication` | `BackendApplication` (bộ khung) | sửa |
| `config/AppProperties` | `config/AppProperties` | S |
| `config/SecurityConfig` | `config/SecurityConfig` (bộ khung) | V |
| `auth/AppUser` | `entity/account/Account` (bộ khung, thêm cột) | V |
| `auth/Role` | `entity/account/Role` (thêm mã role_code) | V |
| `auth/AppUserRepository` | `repository/account/AccountRepository` | V |
| `auth/AppUserPrincipal` | `shared/controller/UserHeader` (bộ khung, thêm trường) | V |
| `auth/AccountService` | `service/account/AccountService` | V |
| `auth/UserSwitchService` | gộp vào `service/auth/AuthService` | V |
| `auth/AuthController` | `controller/AuthController` (bộ khung) | V |
| `auth/AdminUserController` | `controller/AdminAccountController` | V |
| `auth/InitialDataRunner` | `config/InitialDataRunner` | V |
| `auth/AuthDtos` | `dto/auth/...`, `dto/account/...` (mỗi DTO một file) | V |
| `auth/DbUserDetailsService`, `auth/SessionUserRefreshFilter` | thay bằng `middleware/JwtAuthFilter` | X |
| `auth/AppSetting(+Repository)`, bảng `app_setting` | – (không còn dùng từ V2) | X |
| `common/ApiException` | `shared/exception/ApiException` (kế thừa `ResponseStatusException`) | S |
| `common/ApiError` | – (thay bằng `ProblemDetail` của bộ khung) | X |
| `common/GlobalExceptionHandler` | `middleware/GlobalExceptionHandler` + `shared/controller/BaseController` | V |
| `common/FieldLabels`, `common/Limits` | `shared/constant/FieldLabels`, `shared/constant/Limits` | S |
| `common/Money` | `shared/util/Money` | S |
| `errorlog/*` | `entity/errorlog/ErrorLog`, `repository/errorlog/…`, `service/errorlog/ErrorLogService`, `controller/ErrorLogController`, `dto/errorlog/response/*` | S |
| `seller/*` | `entity/seller`, `repository/seller`, `service/seller`, `controller/SellerController`, `dto/seller/*` | S |
| `catalog/*` | `entity/catalog/{Category,Supplier,Product,StockStatus}`, `repository/catalog/*`, `service/catalog/CatalogService`, `controller/CatalogController`, `dto/catalog/{request,response}/*` | S |
| `inventory/*` | `entity/inventory/*`, `repository/inventory/*`, `service/inventory/{InventoryService,StockLedger}`, `controller/InventoryController`, `dto/inventory/*` | S |
| `sales/*` | `entity/order/*`, `repository/order/SalesOrderRepository`, `service/order/OrderService`, `controller/OrderController`, `dto/order/*`, `shared/exception/InsufficientStockException` | S |
| `report/*` | `service/report/{ReportService,ExcelExportService}`, `controller/ReportController`, `dto/report/*` | S |
| `resources/db/migration/V1–V3` (MySQL) | `db/migration/V0002–V0004` (MySQL, gần như chép nguyên) + `V0001` của bộ khung dịch sang MySQL | V |
| `resources/db/demo/V900–V902` | `db/demo/V0900–V0902` | chuyển bằng script |
| `resources/application.yml`, `application-demo.yml` | `application.properties` (bộ khung), `application-demo.properties` | V |
| `resources/ValidationMessages.properties` | giữ nguyên | S |
| `resources/static/**` | `E:\thesis\frontend\**` | sửa |
| `src/test/**` (8 lớp) | `backend/src/test/java/com/thesis/backend/service/**` | S |

## 5. Quyết định refactor R01–R23

> Mỗi quyết định: **Bối cảnh → Quyết định → Lý do → Hệ quả / rủi ro**. Đánh số R để không nhầm với D01–D23 của dự án gốc.

### R01 – Nghiệp vụ là bất biến, đặc tả là `design/NGHIEP_VU.md`
- Mọi quy tắc INV-01…INV-17, thứ tự các bước (ví dụ "khoá sản phẩm rồi mới đọc tồn"), mã lỗi nghiệp vụ, giới hạn giá trị: **giữ nguyên**.
- Chỉ đổi những gì nền tảng mới bắt buộc (CSDL, đăng nhập, định dạng lỗi) – liệt kê đủ ở R04–R13.
- Chú thích tiếng Việt chi tiết trong code gốc được **giữ lại** (chuyển bằng script, không gõ lại).

### R02 – Cấu trúc theo tầng của bộ khung
- Bối cảnh: code cũ chia theo **module** (`catalog/`, `sales/`…), bộ khung chia theo **tầng** (`controller/`, `service/<feature>/`, `repository/<feature>/`, `entity/<feature>/`, `dto/<feature>/{request,response}/`).
- Quyết định: theo bộ khung. Tên feature: `account`, `auth`, `seller`, `catalog`, `inventory`, `order`, `report`, `errorlog`.
- Quy tắc D13 (module gọi nhau qua Service công khai) **vẫn giữ**: service của feature A không gọi repository của feature B (ngoại lệ có chủ đích như cũ: `OrderService` đọc `SellerRepository`).
- Quy ước của bộ khung được áp dụng: trường tiêm phụ thuộc có tiền tố `_` (`private final CatalogService _catalogService;`); DTO mỗi lớp một file trong `request/` hoặc `response/`.
- DTO dùng **record** Java (như code cũ) thay vì lớp Lombok `@Data` như `LoginRequest` – ngắn hơn, bất biến, Jackson 3 hỗ trợ. Hai DTO có sẵn của bộ khung giữ nguyên dạng Lombok.

### R03 – Giữ phiên bản thư viện của bộ khung
- Spring Boot 4.0.10 kéo theo: Spring Framework 7, Spring Security 7, Hibernate 7, **Jackson 3** (gói `tools.jackson.*`, riêng annotation vẫn là `com.fasterxml.jackson.annotation.*`), JUnit 6.
- Chỗ phải đổi so với code cũ: bắt lỗi JSON trong `GlobalExceptionHandler` dùng `tools.jackson.databind.exc.MismatchedInputException` / `InvalidFormatException`; tên trường lỗi lấy qua phản chiếu (reflection) để không phụ thuộc tên hàm `Reference` của Jackson 3 (`getPropertyName` / `getFieldName`).
- Thêm 1 phụ thuộc: `org.apache.poi:poi-ooxml` 5.4.1 (xuất Excel S1a – F16, bắt buộc; cùng phiên bản bản gốc).
- Jackson 3 mặc định **báo lỗi** khi JSON thiếu/null ở trường kiểu nguyên thuỷ (`boolean allowNegativeStock`…). Bản gốc (Jackson 2) coi là `false`/`0` → đặt `spring.jackson.deserialization.fail-on-null-for-primitives=false` để giữ hành vi cũ. Đặt thêm `spring.jackson.deserialization.fail-on-unknown-properties=false` (Boot 3 bỏ qua trường JSON lạ; Boot 4 có trường hợp lại báo lỗi – spring-boot issue #49951). Không dùng công tắc gộp `spring.jackson.use-jackson2-defaults=true` vì chính nó bật lại FAIL_ON_UNKNOWN_PROPERTIES theo issue trên.
- Jackson 3 xếp các trường JSON theo **thứ tự chữ cái** (bản gốc theo thứ tự khai báo) – frontend đọc theo tên nên không ảnh hưởng.
- Spring đọc file `.properties` (kể cả `.env` được import) theo **ISO-8859-1** → giá trị có dấu tiếng Việt phải viết `\uXXXX` (đã làm cho thông tin cửa hàng demo; `.env.example` có ghi chú). Chú thích `#` viết có dấu thoải mái.
- `ValidationMessages.properties` (câu lỗi kiểm tra dữ liệu tiếng Việt) chép nguyên – Hibernate Validator đọc UTF-8.

### R04 – CSDL: GIỮ MySQL 8 như bản gốc (không theo PostgreSQL của bộ khung)
- Bối cảnh: bộ khung đi kèm PostgreSQL 16 (driver, Flyway, `docker-compose.yaml`, `V0001` viết cú pháp PostgreSQL). Phiên 2 đã chuyển cả dự án sang PostgreSQL; **phiên 3, theo yêu cầu của SV ("đang dùng MySQL, không muốn đổi qua PostgreSQL"), đổi lại toàn bộ về MySQL 8**.
- Quyết định: dùng lại **nguyên văn** lược đồ, dữ liệu demo và mọi câu truy vấn MySQL của bản gốc; chỉ phần thuộc bộ khung (bảng `account`) viết lại cho MySQL.
- Thay đổi so với bộ khung:
  - `pom.xml`: `org.postgresql:postgresql` → `com.mysql:mysql-connector-j`; `flyway-database-postgresql` → `flyway-mysql` (phiên bản do Spring Boot quản lý).
  - `application.properties`: URL `jdbc:mysql://…` giống bản gốc (`createDatabaseIfNotExist=true`, `serverTimezone=Asia/Ho_Chi_Minh`, driver `com.mysql.cj.jdbc.Driver`); biến môi trường theo kiểu bộ khung, đổi `POSTGRES_*` → `MYSQL_HOST`, `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD` (mặc định `localhost:3306` / `qlbh_thesis` / `root` / rỗng).
  - Database mặc định **`qlbh_thesis`** (demo `qlbh_thesis_demo`) – KHÔNG dùng chung `qlbh` của dự án gốc: hai bên có bộ migration khác nhau, Flyway sẽ báo lỗi validate.
  - `docker-compose.yaml`: dịch vụ `postgres` → `mysql` (image `mysql:8.4`, tài khoản root / `MYSQL_PASSWORD`). Máy đã cài MySQL thì không cần chạy (trùng cổng 3306).
  - `V0001__create_account_table.sql`: viết lại cho MySQL (xem R07): `UUID … DEFAULT gen_random_uuid()` → `CHAR(36) DEFAULT (UUID())`, `TIMESTAMPTZ` → `DATETIME(6)`, `role_code ~ '^[01]+$'` → `role_code REGEXP '^[01]+$'`. Cần MySQL ≥ 8.0.16 (CHECK có hiệu lực từ bản này).
  - `entity/account/Account`: thêm `@JdbcTypeCode(SqlTypes.CHAR)` cho `id` – Hibernate mặc định lưu UUID trên MySQL dạng `BINARY(16)`, phải chỉ rõ để khớp cột `CHAR(36)` (đọc được khi mở bảng bằng MySQL Workbench).
- Giữ nguyên như bản gốc (không sửa gì cho CSDL): bảng collation `utf8mb4_unicode_ci` → tìm sản phẩm và so trùng tên **không phân biệt hoa thường lẫn dấu** ("ong nhua" ra "Ống nhựa"; "GẠCH ỐP LÁT" trùng "Gạch ốp lát" – đã thử); câu JPQL tìm sản phẩm; hàm `findFirstByName`, `existsByName`, `findFirstByCode`…; SQL thuần của báo cáo dùng `DATE(...)`, `LIMIT`; phân loại lỗi ràng buộc trong `GlobalExceptionHandler` theo câu lỗi MySQL ("duplicate", "foreign key", "out of range"…).
- Cách đã đổi lại (kiểm chứng được): sinh lại bản chuyển "thuần" bằng `port.py` rồi so với bản PostgreSQL → đúng 11 file khác nhau chỉ ở phần PostgreSQL (repository, chú thích "PostgreSQL tự tăng"…) → chép bản thuần đè lên; `GlobalExceptionHandler` sinh lại bằng script bỏ phần SQLSTATE; `CatalogRulesTest` sinh lại với tên hàm gốc. Phần JWT / tài khoản / frontend không liên quan CSDL nên giữ nguyên.

### R05 – Khoá chính: `account` dùng UUID (bộ khung), bảng nghiệp vụ giữ BIGINT
- Bối cảnh: bộ khung dùng UUID cho `account`.
- Quyết định: `account.id` UUID; mọi bảng nghiệp vụ (`product`, `sales_order`…) giữ `BIGINT` tự tăng.
- Lý do: (i) mã chứng từ `HDyyMMdd-xxxxx` / `PNyyMMdd-xxxxx` sinh từ id số (D18); (ii) frontend dùng `Number(id)` cho sản phẩm / đơn ở nhiều chỗ; (iii) dữ liệu demo tham chiếu id số; (iv) id tài khoản nằm trong JWT nên UUID khó đoán là hợp lý, id chứng từ thì không cần.
- Hệ quả: `userId` trong JSON của tài khoản là **chuỗi UUID** – frontend `layout.js`, `admin.js` đã sửa (không còn `Number(...)`).

### R06 – Thời gian
- Thời điểm nghiệp vụ (`order_date`, `receipt_date`, `created_at` của sổ kho, `occurred_at` của nhật ký lỗi…): **giữ `LocalDateTime` + cột `DATETIME`** theo giờ Việt Nam như code cũ (INV-12). JSON trả về giống hệt cũ (`"2026-12-05T20:15:03"`) → frontend không phải sửa; báo cáo nhóm theo ngày dùng `DATE(order_date)` như bản gốc.
- Cột kiểm toán của `account` (bộ khung): giữ `OffsetDateTime`; cột `DATETIME(6)` (MySQL không có kiểu ngày giờ kèm múi giờ – Hibernate tự quy đổi khi ghi / đọc; chỉ dùng để xếp danh sách tài khoản).
- `BackendApplication.main` đặt `TimeZone.setDefault("Asia/Ho_Chi_Minh")`; `hibernate.jdbc.time_zone=Asia/Ho_Chi_Minh`.

### R07 – Flyway là nguồn sự thật của schema
- Bộ khung đặt `spring.jpa.hibernate.ddl-auto=update` → **đổi thành `none`** (như code cũ, D12): Hibernate không được tự sửa bảng; mọi thay đổi qua file `V000n__*.sql`.
- `V0001__create_account_table.sql` của bộ khung viết bằng cú pháp PostgreSQL → **viết lại cho MySQL** (cùng cột, cùng ràng buộc). Được phép vì file chưa từng chạy trên MySQL; **khi đã chạy trên máy rồi thì không sửa nữa** (Flyway kiểm tra checksum) – muốn đổi thì thêm `V0005`, `V0006`…
- Thêm `V0002` (bảng nghiệp vụ = V1 gốc), `V0003` (mở rộng `account`, theo cách của V2 gốc), `V0004` (`error_log` = V3 gốc).
- Dữ liệu demo: `db/demo/V0900–V0902`, chỉ nạp khi chạy profile `demo` (R18). Số 09xx > 000x nên vẫn cần `out-of-order` khi thêm migration thật mới (giống bài học ngày 05/12).

### R08 – Đăng nhập: phiên + form + remember-me + CSRF → JWT của bộ khung
- Bối cảnh: code cũ dùng phiên (session) 12 giờ, form login `POST /login`, cookie "ghi nhớ" 30 ngày, CSRF token. Bộ khung dùng JWT không trạng thái.
- Quyết định: theo bộ khung.
  - `POST /api/auth/login {phone, password, rememberMe}` → `{access_token}` + cookie `refresh_token` (HttpOnly, SameSite=Lax, **path `/api/auth`**, lưu `CacheService` khoá `refresh_token:<uuid>` → `RefreshSession{accountId, rememberMe}`).
  - Ô "Ghi nhớ đăng nhập" giữ ý nghĩa cũ: tích → cookie có hạn 7 ngày (đóng trình duyệt vẫn còn); không tích → cookie phiên (đóng trình duyệt là mất). Phía server phiên luôn sống 7 ngày trượt.
  - Mã lỗi đăng nhập (mới): 401 `BAD_CREDENTIALS` (sai SĐT hoặc mật khẩu – cùng một câu), 401 `ACCOUNT_DISABLED` (bị khoá), 401 `REFRESH_INVALID` (hết phiên khi refresh), 401 `UNAUTHORIZED` (thiếu / sai / hết hạn access token).
  - Access token 15 phút (bộ khung), gửi qua header `Authorization: Bearer ...`; frontend giữ trong `sessionStorage`.
  - `POST /api/auth/refresh` → access token mới; **gia hạn trượt** refresh token thêm 7 ngày (không xoay vòng để tránh 2 tab giành nhau). → "Dùng ít nhất 1 lần/7 ngày thì không phải đăng nhập lại" thay cho "ghi nhớ 30 ngày" (D15 – đề xuất của SV, chưa được khách xác nhận).
  - `POST /api/auth/logout` → xoá refresh token khỏi cache + xoá cookie.
- **Đăng nhập bằng SỐ ĐIỆN THOẠI** (bộ khung) thay cho tên đăng nhập. Tài khoản demo: xem mục 7.
- Rủi ro: refresh token lưu trong cache **bộ nhớ** → khởi động lại máy chủ là mọi người phải đăng nhập lại. Chấp nhận với 1 máy chủ, ít người dùng; nếu cần thì chuyển cache sang Redis/bảng CSDL.
- Trang HTML / CSS / JS mở tự do (trình duyệt không gửi JWT khi mở trang); trang tự gọi `/api/auth/me` (qua refresh nếu cần) và chuyển về `login.html` nếu chưa đăng nhập. Trang không chứa dữ liệu nên an toàn – dữ liệu đều qua API có kiểm quyền.
- Tài khoản ADMIN đầu tiên: `config/InitialDataRunner` tạo từ `APP_ADMIN_PHONE` / `APP_ADMIN_PASSWORD` khi bảng `account` trống (thay `APP_USERNAME` / `APP_PASSWORD`).

### R09 – Vai trò: cột `role_code` dạng chuỗi bit của bộ khung
- Bộ khung: `role_code VARCHAR(32) CHECK (role_code ~ '^[01]+$')`.
- Quyết định: 3 bit theo thứ tự **ADMIN | OWNER | STAFF**: `"100"` = ADMIN, `"010"` = OWNER, `"001"` = STAFF. Mỗi tài khoản đúng 1 vai trò (quy tắc D15 giữ nguyên) – V0003 thêm `CHECK (role_code IN ('100','010','001'))`.
- Ánh xạ nằm duy nhất trong `entity/account/Role` (`Role.fromCode`, `role.code()`). Spring Security vẫn dùng quyền `ROLE_ADMIN/ROLE_OWNER/ROLE_STAFF` → các luật `hasRole` giữ nguyên như cũ.

### R10 – Khoá tài khoản / đổi vai trò có hiệu lực ngay (thay `SessionUserRefreshFilter`)
- `middleware/JwtAuthFilter` (thêm mới – bộ khung chưa có bộ lọc JWT): mỗi yêu cầu có Bearer token → giải mã → **đọc lại tài khoản từ CSDL theo id** → bị khoá thì trả 401 `ACCOUNT_DISABLED`; vai trò, tên, người bán lấy **từ CSDL**, không tin claim trong token.
- Bộ lọc **không** là `@Component` (tránh Spring Boot gắn thêm lần nữa ngoài Spring Security) – tạo bằng `new` trong `SecurityConfig`. Bỏ qua `/api/auth/login|refresh|logout` để token cũ của tài khoản vừa bị khoá không chặn người khác đăng nhập trên cùng máy.
- Lỗi 401/403 của Spring Security được chuyển cho `GlobalExceptionHandler` qua bean `handlerExceptionResolver` → mọi lỗi cùng một khuôn JSON.
- Kết quả giống hệt quy tắc 6.3 của NGHIEP_VU: ADMIN khoá ai thì người đó bị đẩy ra ở thao tác kế tiếp (access token cũ vô dụng), refresh cũng bị từ chối.

### R11 – Đổi người bằng PIN với JWT
- `POST /api/auth/switch {userId, pin}` (phải đang đăng nhập; giữ tên trường `userId` như cũ, kiểu UUID) → kiểm tra PIN → trả `{access_token, me}` (token **của người mới** + thông tin để hiện "Đã đổi sang …") và **gắn lại** refresh token của máy sang người mới (cùng cookie, đổi giá trị trong cache). Từ đó mọi đơn ghi người mới (giống cũ).
- Bộ đếm sai PIN: cũ lưu trong `HttpSession` (**theo phiên trình duyệt** – NGHIEP_VU 6.2). Mới: refresh token chính là "mã phiên trình duyệt" (một lần đăng nhập, giữ nguyên khi đổi người) → khoá cache `pin_switch_failed:<refresh token>` / `pin_switch_blocked:<refresh token>` (TTL 5 phút). Hiếm khi không có cookie thì dùng id tài khoản đang đăng nhập. 5 lần sai → khoá 5 phút (giữ `app.pin.*`).
- Vẫn trả cùng một lỗi `PIN_INVALID` cho mọi nguyên nhân; không đổi sang ADMIN được.

### R12 – Tắt CSRF (theo bộ khung)
- An toàn vì: API xác thực bằng header `Authorization` (trình duyệt không tự gửi khi bị trang lạ dụ gọi); cookie refresh `SameSite=Lax` + chỉ gửi cho `/api/auth/**` + chỉ nhận `POST`; trang lạ không đọc được access token.
- Bỏ `GET /api/csrf` và mọi xử lý CSRF ở frontend.

### R13 – Định dạng lỗi: `ProblemDetail` (RFC 7807) của bộ khung + giữ mã lỗi nghiệp vụ
- Cũ: `{code, message, details}`. Mới (bộ khung): `ProblemDetail` + `traceId`. Gộp lại:
  ```json
  {"type":"about:blank","title":"Conflict","status":409,"detail":"Không đủ hàng…","instance":"/api/orders",
   "code":"INSUFFICIENT_STOCK","details":[…],"traceId":"a1b2c3d4"}
  ```
  `detail` = câu tiếng Việt (thay `message` cũ). `code`, `details` giữ nguyên ý nghĩa cũ. Lỗi 500 có thêm `errorCode` (`E-XXXXXX`, ghi `error_log` như D22).
- `ApiException` giữ tên và cách dùng cũ nhưng **kế thừa `ResponseStatusException`** của bộ khung → `BaseController.handleException` xử lý chung được. Lưu ý: `getMessage()` của lớp cha có tiền tố kiểu `409 CONFLICT "…"`; lấy câu tiếng Việt bằng `getReason()`. Thêm constructor có `cause`.
- Luồng xử lý lỗi: mỗi `@ExceptionHandler` trong `middleware/GlobalExceptionHandler` (chuyển từ bản gốc, giữ chú thích) chọn mã HTTP + `code` + câu tiếng Việt rồi gọi `problem(...)` → bọc thành `ApiException` (giữ lỗi gốc làm cause) → `BaseController.handleException` (bộ khung) ghi log + dựng `ProblemDetail` + `traceId`. Lỗi không có `code` riêng thì `code` = tên mã HTTP (`NOT_FOUND`…).
- Lỗi 500: vẫn ghi `error_log` + mã `E-XXXXXX`; câu `detail` thay bằng câu tiếng Việt có mã (D22) ở **mọi** môi trường (bộ khung che câu lỗi khi `APP_ENV=production`, còn lại trả nguyên `ex.getMessage()` – đã thay để không lộ chi tiết kỹ thuật).
- Câu thông báo trong các service nghiệp vụ **giữ nguyên tại chỗ** (chưa gom vào `ErrorMessage`) để không sai lệch nội dung; các thông báo mới của auth/account đặt trong `ErrorMessage` theo bộ khung. Gom nốt là việc tuỳ chọn (mục 9).

### R14 – Đường dẫn API
- Giữ nguyên toàn bộ `/api/...` nghiệp vụ (frontend không phải sửa). Chỉ nhóm đăng nhập đổi – bảng ở mục 6.

### R15 – Tên trường JSON: giữ camelCase
- Bộ khung có `access_token` (snake_case, chuẩn OAuth) nhưng mọi API nghiệp vụ giữ camelCase như cũ → frontend không phải đổi tên trường. Không bật `PropertyNamingStrategy` toàn cục.

### R16 – Người đang đăng nhập trong controller: `UserHeader` của bộ khung
- `UserHeader` thêm `displayName`, `sellerId` + hàm `role()`, `accountId()`. `JwtAuthFilter` đặt `UserHeader` vào `SecurityContext` → controller dùng `@AuthenticationPrincipal UserHeader me` (thay `AppUserPrincipal`). `BaseController.getUserHeader()` ưu tiên lấy từ `SecurityContext`.
- Theo quy ước bộ khung, **mọi controller `extends BaseController`**. `UserHeader implements AuthenticatedPrincipal` → `authentication.getName()` = SĐT (nhật ký lỗi ghi SĐT thay tên đăng nhập).

### R17 – Frontend ở `E:\thesis\frontend`, backend phục vụ cùng origin
- Copy nguyên trang HTML/CSS/JS cũ sang `frontend/`. Backend phục vụ tệp tĩnh từ `${FRONTEND_DIR:../frontend}` → **cùng origin**, không cần CORS, cookie refresh hoạt động đơn giản.
- Triển khai thật có thể đặt nginx phục vụ `frontend/` và chuyển `/api` sang backend (vẫn cùng origin).
- File sửa: `js/api.js` (Bearer + tự refresh khi 401), `login.html` (đăng nhập bằng SĐT qua JSON), `js/layout.js` (endpoint đổi người, đăng xuất, id UUID), `js/ui.js` (`/api/auth/me`), `js/admin.js` (SĐT thay tên đăng nhập, id UUID).
- Chi tiết `js/api.js`: access token lưu `sessionStorage["access_token"]` (mỗi tab một bản); mọi yêu cầu gửi `Authorization: Bearer …`; gặp 401 thì gọi `POST /api/auth/refresh` **một lần** (nhiều yêu cầu cùng lúc dùng chung một lần refresh) rồi gọi lại; refresh hỏng → `login.html`; `ACCOUNT_DISABLED` → gọi logout + `login.html?disabled`. Lỗi đọc `detail` (dự phòng `message`) nên các trang khác **không phải sửa** (`err.message`, `err.code`, `err.details` như cũ). `Api.download` cũng gửi token. Xuất thêm `Api.setToken` / `Api.getToken`, bỏ `Api.loadCsrf`.
- `login.html`: ô "Số điện thoại", gửi `{phone, password, rememberMe}`, lưu token rồi vào `/`; các nút điền nhanh tài khoản demo đổi sang SĐT 09000000xx. Không còn `?error` (lỗi hiện ngay trên form).
- `js/layout.js`: đổi người xong gọi `Api.setToken(res.access_token)` rồi dùng `res.me`; thẻ chọn người so sánh id dạng chuỗi.

### R18 – Profile demo dùng database riêng (như bản gốc)
- Profile `demo` dùng database `<MYSQL_DATABASE>_demo` (mặc định `qlbh_thesis_demo`), tự tạo nhờ `createDatabaseIfNotExist=true`; Flyway nạp `db/migration` + `db/demo`, `out-of-order=true` – y như `application-demo.yml` của bản gốc. Dữ liệu thật và demo không lẫn nhau.
- (Phiên 2 từng dùng schema `demo` trong cùng database PostgreSQL – đã bỏ cùng PostgreSQL ở phiên 3.)

### R19 – Bỏ những phần không còn dùng
`AppSetting` + bảng `app_setting` (không còn dùng từ V2), `DbUserDetailsService`, `SessionUserRefreshFilter`, `ApiError`, `GET /api/csrf`, cấu hình remember-me, `app.security.remember-me-key`.

### R20 – Phần bộ khung chưa dùng nhưng giữ lại
MinIO trong `docker-compose.yaml` (chưa có nghiệp vụ lưu tệp – để dành ảnh sản phẩm / lưu file Excel); springdoc (Swagger UI tại `/swagger-ui.html`, tiện thử API).

### R21 – Chú thích code
Giữ phong cách của dự án: chú thích tiếng Việt chi tiết, Javadoc không dùng thẻ HTML. File mới viết theo cùng phong cách; file chuyển bằng script giữ nguyên chú thích cũ (chú thích nhắc "MySQL" đúng với thực tế vì dự án giữ MySQL; tên lớp / đường dẫn cũ trong chú thích đã đổi sang đường dẫn mới bằng script).

### R22 – Không biên dịch được trên máy của Claude
- Cả máy cloud lẫn máy ảo gắn với máy SV đều bị chặn `repo.maven.apache.org` (HTTP 403 từ proxy) → không tải được Spring Boot 4 để biên dịch / chạy test.
- Đã kiểm tra được: cú pháp Java (`javac` chế độ parse), cú pháp JS (`node --check`), **toàn bộ migration + dữ liệu demo chạy thật trên MySQL 8.0.46** (phiên 3: máy chủ MySQL tải từ kho Ubuntu, chạy riêng trên máy của Claude) cùng câu kiểm tra INV-03, các ràng buộc (trùng tên, trùng SĐT, mã vai trò), tìm kiếm theo collation và truy vấn báo cáo `DATE()`.
- Mọi file Java ghi trạng thái 🟡 cho tới khi SV chạy `mvnw test` thành công trên máy mình (mục 8). Lỗi (nếu có) dán vào phiên sau để sửa.
- Cách kiểm tra biên dịch gián tiếp đã dùng ở phiên 2 (dùng lại được): VS Code của SV tự biên dịch `backend/target/classes` + `test-classes` bằng JDT; lớp nào có lỗi biên dịch thì JDT vẫn sinh `.class` nhưng nhúng chuỗi "Unresolved compilation problem". Lệnh kiểm tra (trong máy ảo / Git Bash): `grep -rl "Unresolved compilation" backend/target/classes backend/target/test-classes` – rỗng là không có lỗi; đồng thời đếm đủ `.class` cho mọi file `.java`.

### R23 – Test
- Port 8 lớp unit test cũ (35 ca) sang `backend/src/test/java/com/thesis/backend/...` – mỗi lớp test nằm **cùng package với lớp được test** (để gọi được các hàm "package-private" dành cho test như `ReportService.slowMoving(days, now)`, `ExcelExportService.exportRevenueS1a(from, to, today)`):
  `service/catalog/CatalogRulesTest`, `service/order/PaymentRulesTest`, `service/report/{ReportServiceTest, ExcelExportServiceTest}`, `entity/order/SalesOrderPaymentTest`, `shared/constant/FieldLabelsTest` (chuyển bằng script, giữ chú thích; chỉ sửa `AppProperties` còn 4 tham số);
  `service/account/AccountServiceTest` (5 ca cũ), `service/auth/AuthServiceTest` (4 ca cũ của `UserSwitchServiceTest` + 3 ca mới: đăng nhập trả cookie, sai mật khẩu, refresh khi tài khoản bị khoá) – viết lại vì API đổi.
- Kiểm tra bằng tay: không còn chỗ nào trong code chính gọi hàm / trường không `public` ở package khác (bản gốc để entity + service chung package nên có thể dùng; tách theo tầng thì phải công khai – đã rà, không có).
- `BackendApplicationTests.contextLoads` (bộ khung) **cần MySQL đang chạy** (MySQL đã cài trên máy, hoặc `docker compose up -d mysql`) – nó còn kiểm tra luôn Flyway + mọi câu JPQL lúc khởi động, rất có ích sau refactor.

## 6. Thay đổi hợp đồng API (frontend cần biết)

| Cũ | Mới |
|---|---|
| `GET /api/csrf` | bỏ |
| `POST /login` (form, `username`, `password`, `remember-me`) | `POST /api/auth/login` JSON `{phone, password, rememberMe}` → `{access_token}` + cookie `refresh_token`; lỗi 401 `BAD_CREDENTIALS` / `ACCOUNT_DISABLED` |
| `POST /logout` (form) | `POST /api/auth/logout` |
| (cookie phiên) | `POST /api/auth/refresh` → `{access_token}`; hết phiên → 401 `REFRESH_INVALID` |
| `GET /api/me` | `GET /api/auth/me` → `{userId (UUID), phone, displayName, role, sellerId}` (bỏ `username`) |
| `POST /api/me/password`, `POST /api/me/pin` | `POST /api/auth/me/password`, `POST /api/auth/me/pin` |
| `GET /api/session/users` | `GET /api/auth/switchable-users` → `[{userId (UUID), displayName, role}]` |
| `POST /api/session/switch {userId, pin}` → `MeResponse` | `POST /api/auth/switch {userId (UUID), pin}` → `{access_token, me: MeResponse}` |
| `/api/admin/users/**` (`id` số, `username`) | giữ đường dẫn; `id` là UUID, `username` → `phone` (9–11 chữ số); mã lỗi `USERNAME_TAKEN` → `PHONE_TAKEN` |
| Lỗi `{code, message, details}` | `ProblemDetail`: `{status, detail, code, details, traceId, errorCode?}` – `message` → `detail` |
| 401 khi hết phiên → về trang đăng nhập | 401 → frontend tự gọi refresh 1 lần rồi gọi lại; refresh hỏng → về trang đăng nhập; `ACCOUNT_DISABLED` → `/login.html?disabled` |
| Mọi API nghiệp vụ khác | **không đổi** |

## 7. Cách chạy

Trên Windows, PowerShell, thư mục `E:\thesis\backend`:

1. Lần đầu: `copy .env.example .env` rồi điền **user / mật khẩu MySQL** (`MYSQL_USER`, `MYSQL_PASSWORD`), `JWT_SECRET` (≥ 32 ký tự), `APP_ADMIN_PHONE` / `APP_ADMIN_PASSWORD`.
2. CSDL: dùng MySQL 8 đang cài trên máy (như khi chạy dự án gốc) – database `qlbh_thesis` tự tạo ở lần chạy đầu. Máy chưa có MySQL thì `docker compose up -d mysql`.
3. Chạy dữ liệu thật: `.\mvnw.cmd spring-boot:run` → mở `http://localhost:8080` → đăng nhập bằng SĐT/mật khẩu ADMIN trong `.env` → tạo tài khoản chủ cửa hàng.
4. Chạy dữ liệu demo: `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"` (database `qlbh_thesis_demo`, không đụng dữ liệu thật). Tài khoản demo (mật khẩu / PIN giữ như bản gốc):

| SĐT đăng nhập | Mật khẩu | PIN | Vai trò | Tên (người bán) | Tên đăng nhập cũ |
|---|---|---|---|---|---|
| 0900000000 | admin123 | – | ADMIN | Quản trị viên | admin |
| 0900000001 | bo123 | 1111 | OWNER | Bố | bo |
| 0900000002 | me123 | 2222 | OWNER | Mẹ | me |
| 0900000003 | con123 | 3333 | OWNER | Con gái | con |
| 0900000004 | nhanvien123 | 4444 | STAFF | Nhân viên A | nhanvien |

5. Test: `.\mvnw.cmd test` (cần MySQL đang chạy cho `BackendApplicationTests`).
6. Swagger UI: `http://localhost:8080/swagger-ui.html` (gọi API cần đăng nhập: bấm Authorize, dán access token).

## 8. Cách kiểm chứng sau refactor

1. `cd backend` → (MySQL đang chạy) → `.\mvnw.cmd test` (cần `.env`, xem mục 7).
2. Chạy demo, thử bộ hồi quy R1–R16 ở `design/NGHIEP_VU.md` mục 11 và các kịch bản xấu ở `E:\DoAnTotNghiepWeb\docs\review\kich-ban-xau.md`.
3. Kiểm tra bất biến sổ kho INV-03 trên CSDL demo:
   ```sql
   SELECT p.id FROM product p
   JOIN (SELECT product_id, SUM(quantity_change) s FROM stock_movement GROUP BY product_id) m ON m.product_id = p.id
   WHERE m.s <> p.stock_qty;   -- phải rỗng
   ```

## 9. VIỆC TIẾP THEO (làm theo thứ tự)

1. ✅ Lược đồ MySQL + dữ liệu demo (phiên 3 đổi lại từ PostgreSQL).
2. 🟡 Port backend theo bảng mục 4 – xong, chờ biên dịch.
3. 🟡 Port 8 lớp test – xong, chờ chạy.
4. 🟡 Frontend – xong, chờ chạy thử trên trình duyệt.
5. **SV làm trên máy mình** (Claude không tải được thư viện Maven, và quyền đọc `~/.m2` để biên dịch offline đã bị chặn trong phiên 2):
   1. `cd E:\thesis\backend` → tạo `.env` từ `.env.example` (mục 7, điền user / mật khẩu MySQL).
   2. `.\mvnw.cmd test` → nếu lỗi biên dịch / test đỏ: dán nguyên phần `[ERROR]` cho phiên sau sửa.
   3. Chạy demo (mục 7 bước 4) → thử: đăng nhập 0900000002/me123 → bán 1 đơn → đổi người sang Bố (PIN 1111) → xem báo cáo → tải Excel S1a → ADMIN khoá Nhân viên A khi người đó đang mở trang (phải bị đẩy ra) → bộ hồi quy R1–R16 (mục 8).
6. Sau khi chạy được: cập nhật mục 1, 2 (🟡 → ✅) và mục 10 của file này. (Thư mục tạm `_transfer/` Claude dùng để chép file đã được xoá cuối phiên 2.)

Biên dịch đã sạch (mục 1). Rủi ro còn lại là lúc CHẠY (chưa ai chạy thử) – nếu lỗi, xem trước các chỗ này:
1. Khởi động: bean `handlerExceptionResolver` dùng trong `SecurityConfig`; khoá `spring.jackson.deserialization.*`; Flyway chạy V0001–V0004 trên MySQL của máy SV (đã thử trên MySQL 8.0.46; bản 8.0.x cũ hơn 8.0.16 sẽ lỗi ở CHECK / `DEFAULT (UUID())` của V0001 – xem phiên bản bằng `SELECT VERSION();`); user MySQL cần quyền tạo database (root có sẵn).
2. `ddl-auto=none` nên Hibernate không so entity với bảng lúc khởi động: cột lệch tên / kiểu chỉ lộ ra khi gọi API tương ứng → chạy hết các màn hình một lượt.
3. `JWT_SECRET` < 32 ký tự → lỗi khi đăng nhập (khoá HMAC quá ngắn).
4. Trang trắng / 404 trang HTML → kiểm tra `FRONTEND_DIR` (mặc định `../frontend` tính từ thư mục chạy lệnh `backend/`).

### Rà soát 19/12/2026 – còn thiếu gì (theo thứ tự nên làm)
1. ✅ **Lỗi trong Nhật ký lỗi của ADMIN** (22/12): 5 mã `E-…` ngày 12/12 đều là `NoClassDefFoundError …ReportService$1` – do IDE biên dịch lại trong lúc app đang chạy, không phải lỗi code (mục 1). Cách tránh: đừng để `mvnw spring-boot:run` và IDE tự biên dịch cùng ghi vào `backend/target` một lúc; sau khi sửa code thì dừng app rồi chạy lại.
2. ✅ **Báo cáo `report_latex/`** đã sửa theo bản refactor + các góp ý sau demo (22/12, mục 2 dòng 24). Việc còn lại của SV: chạy `.\mvnw.cmd test` rồi điền các ô "…" (`\kq`, nhất là bảng ở Phụ lục B – tệp `Chuong/Phu_luc_C.tex`); chụp 10 ảnh màn hình theo `HUONG_DAN_HINH.md`; xem 14 chỗ `TODO(SV)`. Nếu muốn vẽ lại hình theo mẫu riêng: mở `design/diagram/usecase.drawio` hoặc dán mã `.mmd` / `.puml` vào draw.io (xem `design/diagram/README.md`).
3. ⬜ **Chọn cách triển khai** và ghi vào `design/decisions.md`: D02/D03 đang chọn cloud; nếu chọn máy quán + Cloudflare Tunnel thì ghi quyết định mới (lý do; đánh đổi: cần tên miền, Cloudflare giải mã TLS ở giữa, PC phải bật 24/7).
4. ⬜ **Sửa bảo mật ưu tiên** (`design/BAO_MAT.md` mục 4; sửa xong chạy `.\mvnw.cmd test`): giới hạn đăng nhập sai; mật khẩu ≥ 12 + chặn > 72 byte; tự phục vụ Bootstrap/Chart.js trong `frontend/assets/vendor/`; xoá giỏ nháp khi đăng xuất; xoay vòng refresh token.
5. ⬜ **Nâng Spring Boot** 4.0.10 → 4.2.x (hoặc 4.1.x) trước 31/12/2026 (nhánh 4.0 hết hỗ trợ mã nguồn mở), kiểm tra springdoc tương thích, chạy lại 39 ca test.
6. ⬜ Thử **cài app (PWA)** trên 1 Android + 1 iPhone thật sau khi có HTTPS (`deploy/HUONG_DAN_APP_VA_TU_XA.md` mục 6).
7. ⬜ Bộ ôn tập `E:\trabai\hoc-phanbien` viết theo **code gốc** (phiên, CSRF, remember-me…): nếu bảo vệ bằng bản refactor, các phần kỹ thuật (đăng nhập, bảo mật, kiểm thử, triển khai) cần cập nhật theo JWT. **(22/12) SV dặn: CHƯA sửa bộ này, chỉ nhắc lại cuối mỗi lần trao đổi; sửa khi mọi thứ khác đã ổn** – khi sửa cần thêm cả ảnh sản phẩm, in hoá đơn, che giá nhập, ô tiền bằng chữ, chi phí triển khai.
8. ⬜ Việc bảo vệ còn từ trước (`E:\DoAnTotNghiepWeb\PLAN.md`): slide + kịch bản demo, hướng dẫn sử dụng cho chủ quán, kế hoạch nhập dữ liệu ban đầu, demo khôi phục sao lưu (D03).
9. ⬜ **(22/12) Chạy `.\mvnw.cmd test`** sau đợt sửa 21–22/12 (44 ca / 10 lớp): biên dịch lần đầu các lớp ảnh + `ShopController`; nếu đỏ, dán phần `[ERROR]`.
10. ⬜ **(22/12) Thử in hoá đơn trên máy in thật** khi quán chọn được máy in (A4 / A5 hay máy in nhiệt 80 mm); điền `APP_SHOP_*` trong `.env` (tên, địa chỉ, SĐT… của quán – không ghi vào code / git).
11. ⬜ **(22/12) Chốt cách triển khai với chủ quán** dựa trên bảng chi phí (báo cáo mục 4.5; Sheet: https://claude.ai/artifact/VDZfBvPs5jeqwfx3GBWtuR) rồi ghi quyết định vào `design/decisions.md` (việc 3).

## 10. Nhật ký các phiên làm việc

- **07/12/2026 – phiên 1 (Claude):** đọc bộ khung + code gốc + `NGHIEP_VU.md`; lập kế hoạch và quyết định R01–R23 (file này).
- **07/12/2026 – phiên 2 (Claude):** viết + chạy thật migration V0002–V0004 và demo V0900–V0902 trên PostgreSQL 16. Viết script `port.py` chuyển 78 file Java (giữ chú thích), tách DTO mỗi record một file. Viết tay: `Role`, `Account` (thêm cột), `UserHeader`, `AccountService`, `AuthService` (login / refresh / logout / đổi người PIN), `AuthController`, `AdminAccountController`, `InitialDataRunner`, `JwtAuthFilter`, `SecurityConfig`, `GlobalExceptionHandler` (chuyển từ bản gốc), sửa `BaseController`, `ApiException`, `AppProperties`, `BackendApplication`; truy vấn PostgreSQL (unaccent, CAST, IgnoreCase); `pom.xml`, `application*.properties`, `.env.example`, `ValidationMessages.properties`, `design/frontendInstruction.md`. Toàn bộ qua `javac` parse. Còn: test, frontend (mục 9).
  Tiếp phiên 2: chuyển 8 lớp test (viết lại 2 lớp xác thực), chép + sửa frontend (`api.js` JWT + tự refresh, `login.html` SĐT, `layout.js`, `ui.js`, `admin.js`, `admin.html`). Rà lời gọi chéo package tới thành viên không công khai: không có. Đã đẩy toàn bộ lên `E:\thesis` (qua `_transfer/thesis_p2.tgz`, `thesis_p3.tgz`).
  Kiểm tra thêm cuối phiên 2: chạy thật các câu SQL thuần mới (tìm không dấu, doanh thu theo ngày bằng `CAST`, top bán chạy `LIMIT`, so khớp `upper()` của IgnoreCase) trên PostgreSQL 16 với tham số có kiểu như JDBC – đúng. Xác nhận IDE của SV biên dịch sạch toàn bộ. Thêm `fail-on-unknown-properties=false`.
- **07/12/2026 – phiên 3 (Claude):** SV yêu cầu **giữ MySQL** ("đang dùng MySQL, không muốn đổi qua PostgreSQL") → đổi lại toàn bộ phần CSDL về MySQL 8 (R04 viết lại, R06, R07, R18, R22, R23, mục 7–9 cập nhật). Migration: V0001 (bảng `account` của bộ khung dịch sang MySQL), V0002/V0004 và demo V0900/V0901 chép từ bản gốc, V0003/V0902 cho bảng `account`. Java: 11 file khôi phục về bản chuyển thuần (truy vấn + chú thích MySQL gốc), `GlobalExceptionHandler` về cách phân loại lỗi của MySQL, `Account.id` lưu `CHAR(36)`, `CatalogRulesTest` sinh lại. Cấu hình: `pom.xml` (mysql-connector-j, flyway-mysql), `application*.properties` (`MYSQL_*`, database `qlbh_thesis` / `qlbh_thesis_demo`), `.env.example`, `docker-compose.yaml` (`mysql:8.4`). Kiểm tra: chạy thật trên MySQL 8.0.46 – migration + demo không lỗi, INV-03 = 0, tìm "ong nhua" ra "Ống nhựa", ràng buộc trùng tên / SĐT / mã vai trò chặn đúng.
- **19/12/2026 – phiên 4 (Claude):** SV báo đã demo với GVHD thành công (bản refactor), có 1 lỗi nhỏ trong Nhật ký lỗi ADMIN (sẽ gửi). Làm: chép `report_latex/` từ `E:\DoAnTotNghiepWeb` (42 file, SHA-256 khớp); viết `deploy/` cho bản refactor (Cách 1 Windows + Cách 2 cloud + `HUONG_DAN_APP_VA_TU_XA.md`: PWA + Cloudflare Tunnel/Access), `design/BAO_MAT.md`, `.gitattributes` gốc; thêm PWA (`frontend/assets/manifest.json` + 4 biểu tượng; 7 trang HTML thêm thẻ manifest/biểu tượng – không service worker). Kiểm tra: `docker compose config`, `caddy validate`, `.dockerignore` không lọt `.env`, XML/JSON hợp lệ, `shellcheck`; sao lưu + khôi phục thử/thật chạy thật trên MySQL 8.0.46 với V0001–V0004 + demo (12 bảng khớp). Phát hiện + sửa lỗi: khôi phục thật có thể nạp nhầm bản sao lưu an toàn nếu trùng phút (tên file thêm giây, không ghi đè, khôi phục từ bản chép tạm) – sửa cả bản ở `E:\DoAnTotNghiepWeb\deploy`. Không sửa mã Java. Cập nhật mục 1, 2, 9.
- **21–22/12/2026 – phiên 5 (Claude):** chủ cửa hàng dùng thử, chấm 9/10, giữ PIN 4 số, có 5 góp ý (GY-1…GY-5). Làm: (1) ảnh sản phẩm bằng bảng mới `product_image` (V0005, SV chọn "bảng mới trong MySQL"), 3 API ảnh, chỉ CHỦ được sửa ảnh; (2) in hoá đơn `invoice.html` theo mẫu giấy của quán, 2 khổ A4 / A5 + giấy cuộn, phần địa chỉ khách là dòng chấm gõ tạm khi in, không lưu (SV chọn); thông tin quán lấy từ `APP_SHOP_*` qua `GET /api/shop`; (3) che giá nhập; (4) ô tiền tự chấm + đọc bằng chữ; (5) tra giá thật và lập bảng chi phí cloud / máy quán 1 năm, 3 năm (Sheet). Chẩn đoán 5 lỗi trong Nhật ký lỗi ADMIN (không phải lỗi code – mục 1). Cập nhật `deploy/` (sao lưu có ảnh), `design/*.md` (D24–D26). Sửa toàn bộ `report_latex/` theo code `E:\thesis` + tính năng mới, vẽ lại 6 biểu đồ use case theo đúng quyền trong `SecurityConfig` + giao diện, cập nhật biểu đồ kiến trúc, gói, lớp, ERD, trình tự (thêm đăng nhập JWT, đổi người PIN, lưu ảnh, in hoá đơn), hoạt động, triển khai (2 cách); mã nguồn mọi hình ở `design/diagram/` để SV tự sửa trên draw.io / Mermaid / PlantUML. Kiểm tra: MySQL 8.0 (V0005, sao lưu / khôi phục có ảnh), node, Chrome in PDF, Mermaid CLI, PlantUML, pdflatex + bibtex (109 trang). **Không chạy được `mvnw`** (máy Claude không tải được thư viện) → SV chạy test. Không commit git.

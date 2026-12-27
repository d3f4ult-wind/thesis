# Nhật ký sửa lỗi sau đợt rà soát 25/12/2026

File này để bạn kiểm tra: **vấn đề gì – sửa ra sao – sửa ở file nào – đã thử thế nào**, và cả những chỗ **chưa sửa**.
Xem chính xác từng dòng đã đổi bằng lệnh `git diff` (mình không commit gì, bạn xem xong tự commit).

Ký hiệu: ✅ đã sửa và đã thử · ⏳ chưa làm · 👤 việc bạn phải tự làm · ⚪ biết nhưng để nguyên (có lý do)

**Cách mình thử:** biên dịch và chạy *app thật* (Java 25, Spring Boot 4.0.10, thư viện lấy từ máy bạn) với *MySQL 8.0.46 thật*,
mở bằng trình duyệt Chrome thật với dữ liệu demo. Mốc ban đầu trước khi sửa: 44/44 test đạt.

---

## Phần 1 – Tám lỗi code

| # | Vấn đề | Sửa thế nào | File chính | Kết quả thử |
|---|---|---|---|---|
| 1 ✅ | **Hai máy cùng thu nợ một đơn thì mất tiền trên sổ.** Đơn đã trả 200k, Bố thu 300k, Mẹ (màn hình cũ) thu 400k → sổ ghi 600k thay vì 900k, vẫn báo "thành công" | Màn hình gửi kèm số "khách đã trả" đang hiện (`expectedPaidAmount`). Lệch với CSDL → máy chủ từ chối (409), màn hình tự tải lại đơn | `UpdatePaymentRequest`, `OrderService.updatePayment`, `orders.js` | Bố +100k, Mẹ +50k từ màn hình cũ → bị từ chối, tải lại, thu lại ra đúng 170k. Bắn 10 lần thu cùng lúc → chỉ 1 lần được ghi |
| 2 ✅ | **Mất mạng lúc bấm Lưu rồi bấm lại → 2 đơn, trừ kho 2 lần.** Phiếu nhập hàng cũng bị y hệt (cộng kho 2 lần) | Mỗi giỏ / mỗi phiếu có một mã ngẫu nhiên, bấm lại vẫn gửi mã cũ. Máy chủ thấy mã đã có → trả lại đơn cũ. CSDL có thêm ràng buộc UNIQUE làm lớp chặn cuối | `V0006`, `OrderService.create` (bước 0), `InventoryService.createReceipt` (bước 0), `sale.js`, `inventory.js`, `ui.js` (`newRequestId`) | Cắt mạng ngay sau khi máy chủ lưu → bấm lại: vẫn 1 đơn, tồn 14→13. Cả khi F5 rồi bấm lại. 8 yêu cầu cùng mã bắn cùng lúc → 1 đơn. Giỏ bị sửa sau lần bấm đầu → máy hỏi lại |
| 3 ✅ | **Dò được mã PIN** vì bộ đếm sai nằm theo cookie: đổi cookie, hoặc xen một lần PIN đúng của mình, là đếm lại từ đầu | Đếm theo **người bị thử**, đếm trước khi so PIN, khoá lâu dần: 5 phút → 15 phút → 1 giờ → 24 giờ. PIN đúng của người khác không xoá bộ đếm | `AttemptLimiter` (mới), `AuthService.switchAccount`, `CacheService.increment` | Dùng cả 3 mẹo cũ xen nhau: vẫn khoá sau 5 lần. Gửi 40 yêu cầu cùng lúc: chỉ 5 lần được so PIN |
| 4 ✅ | **Chủ đổi giá đúng lúc giỏ hàng đang mở** → số tiền lưu khác số khách thấy (giá tăng thì tự thành "còn nợ 30k") | Luôn gửi đơn giá đang hiện trên màn hình. Mở lại trang thì báo "Giá niêm yết vừa đổi", không tự đổi giá trong giỏ | `sale.js` (`buildOrderPayload`, `syncCartPrices`) | Giá 320k→350k khi giỏ đang mở: màn hình 320k, lưu 320k, "đã trả đủ". Giá giảm cũng lưu được |
| 5 ✅ | **Sửa sản phẩm ghi đè tồn kho và giá nhập mới.** Có người bán đúng lúc chủ bấm lưu thì tồn quay về số cũ; form mở từ trước thì giá nhập mới bị ghi đè | `updateProduct` / ngừng / kinh doanh lại đều khoá dòng sản phẩm trước khi đọc. Mở form sửa thì tải lại sản phẩm mới nhất. Gửi kèm 2 giá lúc mở form, lệch thì từ chối | `CatalogService`, `ProductRequest`, `products.js` | 20 đơn bán + 20 lần sửa giá cùng lúc → tồn đúng 79. Phiếu nhập đổi giá khi form đang mở → không bị ghi đè |
| 6 ✅ | **Tìm "dien", "den led", "dieu hoa" không ra hàng** vì CSDL coi "d" khác "đ" | Đổi bộ so sánh chữ của `product.name`, `product.code` sang `utf8mb4_0900_ai_ci` | `V0006` | "dien" ra 5, "day dien" 2, "den led" 1, "dieu hoa" 2 sản phẩm; "ong nhua", "gach" vẫn đúng |
| 7 ✅ | **Trang Đơn hàng trên điện thoại** tràn ngang, số tiền bị cắt "16.096.0…" | 3 thẻ số liệu thành 3 dòng trên màn hẹp | `orders.html`, `app.css` | Đo ở 360 / 390 / 412 / 768 / 1024 / 1366px: không trang nào tràn |
| 8 ✅ | **Ghi nhầm số khách trả thì không có chỗ sửa giảm** (máy chủ cho phép nhưng màn hình không có nút) | Thêm nút "Sửa số đã trả", chỉ Chủ thấy, bắt buộc ghi lý do, có hỏi lại. Lý do tự nối vào ghi chú đơn | `orders.js`, `OrderService.updatePayment` | Sửa 170k → 70k được, ghi chú "Sửa số đã trả 170.000 đ thành 70.000 đ, lý do: gõ nhầm số". Nhân viên không thấy nút |

### Sửa thêm trong lúc làm phần 1

| | Vấn đề | Sửa thế nào | File |
|---|---|---|---|
| ✅ | Kiểm kê: đang đi đếm thì có người bán, số lưu vào bị sai mà không báo | Gửi kèm tồn đang thấy, lệch thì báo "đếm lại" | `AdjustStockRequest`, `InventoryService.adjust`, `inventory.js` |
| ✅ | Nút "Xác nhận đơn" trên máy bàn bị đẩy xuống dưới khi giỏ có từ 3 món (phải cuộn) | Khối tổng tiền + nút dính ở đáy màn hình | `index.html`, `app.css` |
| ✅ | Nút "Đơn còn nợ" chỉ tìm 3 tháng gần nhất, nợ cũ hơn bị khuất | Tìm 5 năm; máy chủ bỏ giới hạn số ngày riêng cho đơn còn nợ | `orders.js`, `orders.html`, `OrderService.search` |
| ✅ | Máy tính bảng dựng dọc (768px): thanh trên cùng tràn 162px, nút Tài khoản bị khuất | Thu gọn thanh trên cùng ở cỡ màn này | `app.css` |
| ✅ | Sửa / khôi phục sản phẩm xong thì API báo nhầm là sản phẩm chưa có ảnh | Gắn lại phiên bản ảnh vào kết quả trả về | `CatalogController` |
| ✅ | Số tiền trong câu báo lỗi viết liền "1500000 đ" khó đọc | Thêm `Money.vnd()` → "1.500.000 đ" | `Money`, `OrderService`, `InventoryService` |
| ✅ | Comment cũ / sai: "TODO F18" (đã làm xong từ lâu), hai khối Javadoc chồng nhau | Xoá, viết lại cho đúng hàm | `OrderController`, `OrderService`, `CatalogService` |
| ✅ | Chưa có `.gitignore` ở gốc dự án nên `deploy/cloud/.env`, file mật khẩu sao lưu có thể bị commit nhầm | Thêm `.gitignore` | `.gitignore` |

---

## Phần 2 – Bảo mật (CSDL, backend, frontend)

Cách làm: đóng vai kẻ tấn công, gọi thẳng vào app thật bằng script chứ không chỉ bấm trên giao diện.

### Backend – đăng nhập và phiên

| | Vấn đề | Sửa thế nào | File | Kết quả thử |
|---|---|---|---|---|
| ✅ | Đăng nhập sai bao nhiêu lần cũng được | Sai 5 lần từ một máy thì khoá cặp **SĐT + máy đó** (máy khác của chủ vẫn vào được). Thêm hai mức chặn: một máy thử nhiều SĐT (30 lần/giờ), nhiều máy cùng dò một SĐT (50 lần/giờ) | `AuthService.login`, `AttemptLimiter`, `application.properties` (`app.login.*`) | Lần thứ 6 báo 429 kể cả khi đúng mật khẩu. Bịa header `X-Forwarded-For` không thoát được |
| ✅ | SĐT không có tài khoản thì trả lời ngay, có tài khoản thì chậm → bấm giờ là biết ai có tài khoản | Không có tài khoản vẫn so với một chuỗi băm giả cho tốn thời gian như nhau | `AuthService` (`DUMMY_HASH`) | SĐT không tồn tại cũng mất ~0,25 giây |
| ✅ | Mật khẩu tối thiểu 6 ký tự, "12345678" cũng nhận; dài quá 72 byte thì app báo lỗi 500 | Ít nhất 8 ký tự, chặn mật khẩu phổ biến / dãy số / chứa SĐT; đếm theo byte. PIN không nhận 1111, 1234 | `SecretRules` (mới), các DTO tài khoản, `admin.js`, `layout.js` | Các mật khẩu yếu đều bị từ chối kèm lý do. Tài khoản cũ vẫn đăng nhập được, lần đổi sau mới áp dụng |
| ✅ | Đổi / đặt lại mật khẩu xong, máy khác vẫn dùng tiếp được 7 ngày | Mỗi tài khoản có số phiên bản, ghi vào token. Đổi mật khẩu / PIN hoặc bị khoá thì số tăng, token cũ bị từ chối **ngay** | `V0007` (`account.session_version`), `Account.revokeSessions`, `JwtAuthFilter`, `AuthService.renewSession` | Máy vừa đổi dùng tiếp bình thường, máy kia bị đưa về trang đăng nhập |
| ✅ | Ô "mật khẩu hiện tại" dò được không giới hạn (mượn máy đang mở là dò được) | Sai 5 lần thì khoá 5 phút | `AccountService` | Có unit test |
| ✅ | Token (JWT) chứa SĐT, vai trò – ai nhặt được cũng đọc ra | Chỉ còn mã tài khoản và số phiên bản | `JWTService` | Token giả (sửa nội dung, `alg=none`, ký khoá khác) đều bị 401 |
| ✅ | Đăng nhập một lần rồi dùng mãi được nếu ngày nào cũng mở | Tối đa 30 ngày phải gõ lại mật khẩu | `AuthService.refresh` | Có unit test |
| ✅ | Cookie phiên đặt `SameSite=Lax` | Đổi thành `Strict` | `AuthService` | Đăng nhập, F5, đổi người vẫn bình thường |
| ⚪ | Refresh token không đổi mã sau mỗi lần dùng | **Để nguyên.** Đổi mã liên tục thì mạng chập chờn là bị văng ra khỏi app. Đã giảm rủi ro bằng cookie HttpOnly + Strict, giới hạn 30 ngày, thu hồi được khi đổi mật khẩu | – | – |

### Backend – phần khác

| | Vấn đề | Sửa thế nào | File | Kết quả thử |
|---|---|---|---|---|
| ✅ | **(mới tìm ra) Làm sập app không cần tài khoản:** gửi 6 yêu cầu đăng nhập nặng 90 MB cùng lúc là hết bộ nhớ | Từ chối dữ liệu gửi kèm quá 1 MB trước khi đọc (ảnh sản phẩm có giới hạn riêng) | `RequestSizeFilter` (mới) | Trước: `OutOfMemoryError`. Sau: 20 yêu cầu 90 MB cùng lúc đều bị trả 413 ngay, app vẫn chạy |
| ✅ | Không biết ai sửa tiền, ai huỷ đơn, ai kiểm kê, ai nhập hàng, ai đổi giá | Bảng `activity_log`, chỉ ghi thêm, không có chức năng sửa / xoá. Chủ xem ở Báo cáo → **Nhật ký** và trong từng đơn; Quản trị chỉ thấy việc về tài khoản | `V0007`, gói `activity` (entity, repository, service, controller), `activity.js`, `orders.js` | Thu tiền, sửa giảm, khoá PIN đều có dòng nhật ký; không có mật khẩu / PIN trong nhật ký; nhân viên gọi API bị 403 |
| ✅ | IP trong nhật ký lấy từ `X-Forwarded-For`, người gửi tự bịa được; `X-Trace-Id` nhận chữ gì cũng ghi vào log | Dùng địa chỉ kết nối thật; mã trace chỉ nhận chữ, số, gạch nối | `ClientIp` (mới), `BaseController` | Xem dòng "đăng nhập sai" ở trên |
| ✅ | Swagger và in câu SQL bật mặc định | Mặc định tắt. Muốn dùng khi lập trình: đặt `SWAGGER_ENABLED=true` / `SHOW_SQL=true` trong `.env` | `application.properties`, `.env.example` | `/swagger-ui.html`, `/v3/api-docs` trả 404 |
| ✅ | Quên đổi cấu hình khi chạy thật (khoá JWT mẫu, MySQL root, chế độ demo) | Chạy thật mà gặp một trong các lỗi này thì app **từ chối khởi động**; lúc lập trình chỉ cảnh báo | `StartupSafetyCheck` (mới), `InitialDataRunner` | Chạy `APP_ENV=production` + demo → dừng, in lý do |
| ✅ | Gõ `%` hoặc `_` vào ô tìm hàng thì ra tất cả sản phẩm | Coi là chữ bình thường | `ProductRepository.search`, `CatalogService.searchProducts` | Tìm `%` ra 0 sản phẩm |
| ✅ | MySQL rớt giữa lúc lưu đơn thì app tưởng người dùng tắt trình duyệt, trả về phản hồi rỗng, màn hình trông như đã lưu xong | Xét lỗi CSDL trước: đây là lỗi thật, báo cho người dùng kèm mã lỗi và ghi vào Nhật ký lỗi | `GlobalExceptionHandler.isClientAbort` | Có unit test |
| ✅ | Phân quyền: kiểm tra lại toàn bộ | Không phải sửa | `SecurityConfig` | 45 API × 4 loại người (khách, quản trị, chủ, nhân viên) = 180 trường hợp đều đúng |
| ✅ | SQL injection: kiểm tra lại | Không phải sửa | – | 4 chuỗi tấn công quen thuộc chỉ bị coi là chữ thường |
| ⚪ | Spring Boot 4.0 hết hỗ trợ miễn phí 31/12/2026; bản Tomcat đi kèm (11.0.27) có lỗi đã vá ở 11.0.29 và 11.0.30 | **Để nguyên bản 4.0.10** cho tới khi bảo vệ xong: đây là bản mới nhất của nhánh 4.0, đã có các bản vá tháng 11. Các lỗi Tomcat nặng đều thuộc phần app không dùng (HTTP/2, AJP, cụm máy chủ, WebDAV), chỉ còn vài lỗi mức thấp. Trước khi cho cửa hàng dùng thật thì nâng lên nhánh 4.1 hoặc 4.2. Muốn vá riêng Tomcat ngay bây giờ: thêm `<tomcat.version>11.0.30</tomcat.version>` vào mục `<properties>` của `pom.xml` rồi chạy lại toàn bộ test (mình chưa thử được vì máy thử không tải được thư viện mới) | `pom.xml` | – |
| ⚪ | Phiếu nhập đã lưu chưa xem lại được từng dòng hàng | **Để nguyên, ghi lại làm hướng phát triển.** Từng dòng vẫn tra được ở Sổ kho của mỗi sản phẩm. Muốn làm: thêm `GET /api/inventory/receipts/{id}` và một hộp thoại xem chi tiết | `InventoryController`, `inventory.js` | – |

### Cơ sở dữ liệu

| | Vấn đề | Sửa thế nào | File | Kết quả thử |
|---|---|---|---|---|
| ✅ | Quy tắc về tiền chỉ có trong code Java | Thêm ràng buộc CHECK: tổng = tiền hàng − giảm giá; đã trả ≤ tổng; trạng thái khớp số tiền; thành tiền = giá × số lượng; sổ kho không ghi dòng 0 | `V0008` | Sửa tay bằng câu UPDATE sai → MySQL từ chối cả 5 kiểu. Dữ liệu demo và 148 đơn cũ đều qua |
| ✅ | Sửa một ô mà câu UPDATE ghi đè cả dòng | `@DynamicUpdate`: chỉ ghi cột thật sự đổi | `Product`, `Account` | |
| ✅ | App nối MySQL bằng `root` | Khi chạy thật app từ chối `root`. Bộ triển khai đã có sẵn tài khoản ít quyền `qlbh_app` | `StartupSafetyCheck`, `deploy/windows/tao-user-mysql.sql` | |
| ⚪ | Tên, SĐT khách không mã hoá trong CSDL | **Để nguyên.** Mã hoá từng cột thì không tìm theo tên / SĐT được. Dựa vào: không mở cổng MySQL ra ngoài, ổ đĩa mã hoá, bản sao lưu mã hoá | – | – |

### Giao diện

| | Vấn đề | Sửa thế nào | File | Kết quả thử |
|---|---|---|---|---|
| ✅ | Bootstrap, icon, biểu đồ, phông chữ tải từ trang ngoài: trang đó bị sửa file là mã độc chạy trong app | Đặt sẵn trong dự án, có bảng mã SHA-256 để đối chiếu. Mất Internet app vẫn chạy | `frontend/assets/vendor/`, 8 trang HTML, `WebConfig` (mới) | Chặn hết Internet, cả 8 trang vẫn đủ phông, icon, biểu đồ |
| ✅ | Chưa có CSP (quy định trình duyệt chỉ chạy script của mình) | Thêm header CSP, bỏ mọi `onclick="..."` và script viết thẳng trong trang | `SecurityConfig`, `login.js` (mới), `sale.js` | Chèn `<script>` và `onerror` vào trang → trình duyệt không chạy |
| ✅ | Trang đăng nhập hiện sẵn SĐT + mật khẩu demo kể cả khi chạy thật | Lấy từ API, API chỉ trả dữ liệu ở chế độ demo | `DemoAccountController` (mới), `login.html`, `login.js` | Chạy thật: danh sách rỗng, mã nguồn trang không còn mật khẩu |
| ✅ | Đăng xuất xong, giỏ nháp (tên, SĐT khách) vẫn còn trên máy | Xoá khi đăng xuất hoặc khi tài khoản bị khoá. Hết phiên bình thường thì giữ lại để làm tiếp | `api.js` | |
| ✅ | XSS: kiểm tra lại | Không phải sửa | – | Đặt tên khách, ghi chú, tên hàng là đoạn mã độc → 6 trang chỉ hiện chữ, không chạy |

### Bộ triển khai và chỗ dọn dẹp

| | Vấn đề | Sửa thế nào | File |
|---|---|---|---|
| ✅ | Quên thay mật khẩu mẫu `DOI_MAT_KHAU_...` của MySQL | App từ chối chạy thật khi còn mật khẩu mẫu | `StartupSafetyCheck` |
| ✅ | Chạy thử bằng `chay-thu.bat` rồi vào từ điện thoại qua Cloudflare: máy nào cũng hiện IP `127.0.0.1`, một người gõ sai là cả nhà bị khoá chung | Thêm tham số `--server.forward-headers-strategy=native` như bản chạy dịch vụ | `deploy/windows/chay-thu.bat` |
| ✅ | Tài liệu triển khai còn ghi "cần Internet mới hiện đúng", "chưa giới hạn đăng nhập sai", "39 ca / 44 ca", dẫn nhầm mục | Viết lại cho khớp, thêm cách xử lý khi app báo `Cấu hình chưa an toàn` hoặc bị khoá đăng nhập | `deploy/*.md` |
| ✅ | Lệnh đặt lại mật khẩu ADMIN bằng tay không đẩy các máy đang đăng nhập ra | Thêm `session_version = session_version + 1` vào câu lệnh | `deploy/HUONG_DAN_*.md` |
| ✅ | Code thừa và ghi chú trỏ tới file không còn (`static/...`, `docs/...`, `AGENTS.md`, `PLAN.md`, bảng `app_user`) | Xoá hàm không ai gọi (`ApiException.notImplemented`), sửa ghi chú | nhiều file |

### Trước khi chạy bản mới lần đầu

(Chạy `.\mvnw.cmd test` cũng tính là lần chạy đầu: có một test bật cả app lên nên migration sẽ chạy trên CSDL ghi trong `.env`.)

1. Sao lưu database `qlbh_thesis`. Dùng MySQL Workbench (Server → Data Export), hoặc gõ trong PowerShell (sửa đường dẫn nếu máy bạn cài MySQL chỗ khác):

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqldump.exe" -u root -p --single-transaction --hex-blob --result-file=E:\sao_luu_qlbh_thesis.sql qlbh_thesis
```

   Nhớ dùng `--result-file`, đừng dùng dấu `>`: PowerShell cũ ghi file kiểu UTF-16, nạp lại sẽ hỏng chữ tiếng Việt.

2. Chạy câu này trong MySQL, ra **0 dòng** là yên tâm. Có dòng nào thì sửa trước, nếu không `V0006` hoặc `V0008` sẽ báo lỗi và app không khởi động. (Dữ liệu demo: 0 dòng.)

```sql
SELECT 'sales_order' AS bang, id, 'tổng tiền khác (tiền hàng trừ giảm giá)' AS loi FROM sales_order
 WHERE total_amount <> subtotal - discount_amount
UNION ALL
SELECT 'sales_order', id, 'khách trả nhiều hơn tổng đơn' FROM sales_order
 WHERE paid_amount > total_amount
UNION ALL
SELECT 'sales_order', id, 'trạng thái thanh toán không khớp số tiền đã trả' FROM sales_order
 WHERE payment_status <> CASE WHEN paid_amount = total_amount THEN 'PAID' WHEN paid_amount = 0 THEN 'UNPAID' ELSE 'PARTIAL' END
UNION ALL
SELECT 'sales_order_item', id, 'thành tiền khác (đơn giá nhân số lượng)' FROM sales_order_item
 WHERE line_total <> ROUND(unit_price * quantity, 0)
UNION ALL
SELECT 'stock_receipt_item', id, 'thành tiền khác (giá nhập nhân số lượng)' FROM stock_receipt_item
 WHERE line_total <> ROUND(cost_price * quantity, 0)
UNION ALL
SELECT 'stock_movement', id, 'dòng sổ kho có số lượng bằng 0' FROM stock_movement
 WHERE quantity_change = 0
UNION ALL
SELECT 'product', MIN(id), 'hai mã hàng chỉ khác nhau chữ d và đ (mã DEN và ĐEN)' FROM product
 WHERE code IS NOT NULL GROUP BY code COLLATE utf8mb4_0900_ai_ci HAVING COUNT(*) > 1;
```

   Lỡ chạy rồi mới báo lỗi thì đừng sửa tay tiếp, vì MySQL không tự quay lại như cũ khi đang đổi bảng dở. Nạp lại bản sao lưu ở bước 1, sửa các dòng câu trên chỉ ra, rồi mở app lại.
   Với database demo thì dễ hơn: xoá `qlbh_thesis_demo`, chạy app ở chế độ demo, app tự tạo lại từ đầu.

3. Nếu hay dùng Swagger: thêm `SWAGGER_ENABLED=true` vào `backend/.env`.
4. Chạy app một lần: Flyway tự chạy `V0006`, `V0007`, `V0008`. Mọi người phải đăng nhập lại (bình thường, khởi động lại app là vậy).

## Phần 3 – Test cho phần tiền và kho

Trước: 44 ca, 10 lớp. Giờ: **117 ca, 18 lớp, đạt hết** (chạy thật với thư viện của dự án, JDK 25, MySQL 8.0).

Bạn chạy lại trên máy bạn: mở PowerShell ở `E:\thesis\backend`, gõ `.\mvnw.cmd test`, cuối cùng phải thấy `Tests run: 117, Failures: 0, Errors: 0` và `BUILD SUCCESS`.

| | Trước đây chưa có test cho | Lớp test | Số ca |
|---|---|---|---|
| ✅ | Bán hàng: tính tiền, bớt giá, đặt cọc, làm tròn, thiếu hàng, "Vẫn bán", hàng đã ngừng, bấm lưu hai lần, huỷ đơn | `OrderServiceTest` (mới) | 13 |
| ✅ | Nhập hàng, kiểm kê, và bán – nhập – kiểm kê – huỷ ngẫu nhiên 500 lần rồi đối chiếu tồn với sổ kho | `InventoryServiceTest` (mới) | 8 |
| ✅ | Sổ kho: đổi tồn và ghi sổ luôn đi cùng nhau | `StockLedgerTest` (mới) | 2 |
| ✅ | Thu nợ từ màn hình cũ, giảm tiền phải có lý do | `PaymentRulesTest` | +2 |
| ✅ | Dò PIN, dò mật khẩu, mật khẩu yếu, đổi mật khẩu thì máy khác bị đẩy ra | `AuthServiceTest` (+8), `AttemptLimiterTest` (mới), `SecretRulesTest` (mới), `AccountServiceTest` (+4) | 37 |
| ✅ | Nhật ký ghi đúng người, quản trị viên không xem được chuyện mua bán | `ActivityLogServiceTest` (mới) | 4 |
| ✅ | Mất kết nối CSDL thì phải báo lỗi; form sửa sản phẩm cũ; cấu hình không an toàn | `GlobalExceptionHandlerTest` (mới), `CatalogRulesTest` (+1), `StartupSafetyCheckTest` (mới) | 7 |

`FakeShop` là "cửa hàng giả" dùng chung cho các test: code nghiệp vụ là code thật, chỉ có phần nói chuyện với MySQL là giả.

**Test có bắt được lỗi thật không?** Mình cố ý phá code 19 chỗ, mỗi lần một chỗ (bỏ khoá huỷ hai lần, trừ kho sai dấu, làm tròn xuống, bỏ kiểm tra giảm giá…).
Cả 19 lần đều có test báo hỏng.

**Những thứ test này không thử được:** khoá dòng khi nhiều máy bấm cùng lúc và rollback, vì MySQL là giả. Phần đó mình thử riêng trên app thật:
8 yêu cầu lưu cùng một giỏ → 1 đơn; 20 đơn bán và 20 lần sửa giá cùng lúc → tồn đúng; 10 máy thu cùng một đơn → 1 máy được, 9 máy báo tải lại.

## Phần 4 – Báo cáo LaTeX

Mình viết lại hầu hết các đoạn văn (Chương 1–6, tóm tắt, phụ lục) bằng câu ngắn, xưng "em", bỏ các câu kiểu quảng cáo hoặc dịch máy.
Ý và số liệu giữ nguyên, chỗ nào code đã đổi thì sửa theo code. Đọc lại một lượt, thấy câu nào không giống cách bạn nói thì cứ sửa tiếp.

### Trình bày

| | Vấn đề | Sửa thế nào | File |
|---|---|---|---|
| ✅ | Mục lục ghi sai số trang của Tài liệu tham khảo và Phụ lục | Để LaTeX tự ghi (`heading=bibintoc`, đổi thứ tự lệnh phụ lục) | `DoAn.tex` |
| ✅ | Bìa và bìa lót tràn sang trang thứ hai | Giảm khoảng trống `\vspace` | `Bia.tex`, `Bia_lot.tex` |
| ✅ | Bảng kịch bản, bảng test có chữ đè sang cột bên | Chỉnh lại độ rộng cột | `4_Ket_qua_thuc_nghiem.tex`, `Phu_luc_C.tex` |
| ✅ | **Chữ trong hình quá nhỏ khi in** (nhiều hình chỉ 2–4 pt, in A4 ra không đọc được) | Vẽ lại **27 hình**: ít khối hơn, chữ to hơn, giờ từ 6 đến 10 pt. ERD tách làm hai hình | `design/diagram/**`, `Hinhve/*.png` |
| ✅ | Tài liệu tham khảo: tên cơ quan bị đảo thành họ – tên, ngày truy cập sai định dạng, tên thông tư 152 chưa đúng | Sửa `.bib` | `Danh_sach_tai_lieu_tham_khao.bib` |

### Nội dung lệch với code

| | Vấn đề | Sửa thế nào |
|---|---|---|
| ✅ | "Menu bên trái", "JUnit 5", "không bao giờ bán vượt tồn", chỗ nói 4 chỗ nói 6 đóng góp | Menu ở trên cùng; JUnit 6; bán vượt tồn được nếu người bán chọn "Vẫn bán"; thống nhất 6 giải pháp, 4 cái đầu là chính |
| ✅ | Chưa có các phần mới làm | Thêm: mã lần bấm lưu, so số cũ trên màn hình, giới hạn gõ sai, phiên bản đăng nhập, nhật ký thao tác, ràng buộc CHECK, CSP và thư viện đặt sẵn |
| ✅ | Số liệu cũ | 13 bảng, 8 tệp Flyway, 11 controller, 57 API, 117 ca test trong 18 lớp, 47 kịch bản bất thường |
| ✅ | Phụ lục thiếu đặc tả "Xem nhật ký thao tác" | Thêm UC-R06 |

### Hình: sửa ở đâu

Mỗi hình có file nguồn ở `design/diagram/` (ghi ngay trên lệnh `\hinhve` trong file .tex). File `.mmd` dán vào mermaid.live hoặc draw.io
(Arrange → Insert → Advanced → Mermaid), file `.puml` dán vào plantuml.com, `usecase.drawio` mở bằng draw.io.

### Hình và trình bày, đợt 2

| | Vấn đề | Sửa thế nào | File |
|---|---|---|---|
| ✅ | Thiếu 9 ảnh giao diện và phác thảo màn hình | Chụp từ app thật chạy dữ liệu demo; vẽ phác thảo khung xám (sửa bằng draw.io) | `Hinhve/ui_*.png`, `mockup_ban_hang.png`, `design/diagram/mockup-ban-hang.drawio` |
| ✅ | 82 chỗ chữ hoặc bảng tràn ra lề phải | Chỉnh độ rộng cột, cho địa chỉ web tự ngắt dòng. Giờ còn 0 | `DoAn.tex`, `Chuong/*.tex` |
| ✅ | Bảng đặc tả use case nhảy cả ô sang trang sau, để lại khoảng trắng lớn | Mỗi bước là một dòng riêng nên bảng ngắt trang được | `2_Khao_sat.tex`, `Phu_luc_B.tex` |
| ✅ | Tài liệu tham khảo in thừa cặp ngoặc rỗng "()" | Bỏ | `DoAn.tex` |

### Lỗi app tìm ra trong lúc chụp hình và đi thử từng ca

| | Vấn đề | Sửa thế nào | File |
|---|---|---|---|
| ✅ | Màn 1280, hoặc màn 1366 phóng to 110%: chữ menu gãy hai dòng, tên người bán bị cắt ("Mẹ" thành "M..") | Chữ luôn một dòng, màn hẹp thì ẩn bớt chữ phụ. Đo 24 cỡ màn từ 360 tới 1920px, không tràn | `app.css` |
| ✅ | Bấm chọn nhanh nhiều món thì thông báo "Đã thêm" xếp chồng, che giỏ hàng | Chỉ giữ thông báo mới nhất | `ui.js` |
| ✅ | Sổ doanh thu Excel: tên quán dài bị che mất đuôi, câu "Kèm theo Thông tư… của Bộ trưởng Bộ Tài chính" bị cắt | Cho xuống dòng, tăng chiều cao dòng | `ExcelExportService` (thêm kiểm tra vào test có sẵn) |
| ✅ | Ô "Khách trả" để trống thì đơn tự thành **đã trả đủ**, dễ mất dấu khoản nợ | Bắt nhập số, hoặc bấm "Trả đủ" / "Nợ hết" | `sale.js`, `index.html` |
| ✅ | **Không huỷ được đơn trên giao diện.** Bấm "Huỷ đơn" → "Tiếp tục huỷ" thì hộp xác nhận bước 2 không hiện ra. Code bản gốc cũng viết như vậy, không phải do đợt sửa này | Nguyên nhân: hộp bước 1 đang mờ dần thì đã gọi mở hộp bước 2, Bootstrap bỏ qua lệnh mở. Sửa 26/12: chờ hộp bước 1 đóng hẳn rồi mới trả kết quả. Đã thử: huỷ đủ 2 bước, bấm Quay lại ở bước 2 (đơn còn nguyên), hai tab cùng huỷ một đơn (chỉ hoàn kho 1 lần), bấm rất nhanh | `ui.js` (`confirmModal`) |
| ✅ | Gõ số lượng 0,125 thì câu báo ở góc màn hình ghi nhầm "phải lớn hơn 0" | Ghi đủ quy tắc: phải lớn hơn 0, tối đa 2 chữ số sau dấu phẩy | `sale.js` |

### Theo yêu cầu của bạn (26/12/2026)

| | Yêu cầu | Làm thế nào | File |
|---|---|---|---|
| ✅ | Xem giá nhập của **riêng một sản phẩm**, các sản phẩm khác vẫn che | Bấm thẳng vào ô `•••••• 👁` của món đó. Mỗi lúc chỉ hiện một món: bấm sang món khác thì món trước tự che. Tự che sau 30 giây hoặc khi rời trang. Bấm vào ô này không mở form sửa. Nút trên đầu cột đổi tên thành "Hiện hết / Che hết" | `products.js` (`toggleOneCost`), `products.html`, `app.css` |

| ✅ | Hiểu thật rõ **nghiệp vụ**: mọi luật của app, trang nào nối với trang nào, làm gì thì bảng nào đổi, vì sao làm như vậy | Rà lại thì đã có `NGHIEP_VU.md`, nhưng viết kiểu bản luật cho người sửa code, khó đọc, và nhiều chỗ còn tả bản cũ (PostgreSQL, đăng nhập bằng cookie phiên, `me/me123`). Làm hai việc: (1) viết mới `GIAI_THICH_NGHIEP_VU.md` để học, đi theo "một ngày ở quán", số liệu trước và sau lấy thật từ MySQL; (2) sửa `NGHIEP_VU.md` cho khớp code hiện tại, thêm 3 luật chung INV-18, 19, 20 và mục 6.25 Nhật ký thao tác | `design/GIAI_THICH_NGHIEP_VU.md`, `design/NGHIEP_VU.md` |

### Đi thử các ca kiểm thử tay (các ô kết quả còn để "...")

Mình thao tác bằng giao diện trên app thật chạy dữ liệu demo: **cả 21 ca đều đúng như báo cáo ghi** (20 ca cũ và ca mới GN-03 xem giá nhập từng món).
Các ô kết quả mình vẫn để trống. Bạn nên tự bấm lại một lượt rồi mới điền "Đạt", vì thầy cô có thể bảo làm lại ngay tại chỗ.

### Hai chương trình tự thử (thư mục `tools/`, hướng dẫn ở `tools/README.md`)

| | Chương trình | Thử gì | Kết quả |
|---|---|---|---|
| ✅ | `ThuDongThoi.java` | Bắn nhiều yêu cầu cùng một lúc: 10 máy bán cái cuối cùng, bấm lưu 8 lần, vừa bán vừa sửa giá, 10 máy cùng thu nợ, 5 máy cùng huỷ đơn… | 8/8 đạt. Thử bỏ khoá trong code rồi chạy lại thì báo hỏng 4 mục (2 máy cùng bán được cái cuối cùng), nghĩa là chương trình thử bắt được lỗi thật |
| ✅ | `ThuBaoMat.java` | 45 API × 4 loại người, dò PIN, dò mật khẩu, vé giả, câu SQL trong ô tìm, file giả làm ảnh, câu báo lỗi có lộ gì không… | 15/15 đạt |

Chỉ chạy được ở chế độ demo, app chạy thật thì tự dừng. Chương 5.1 và 5.3 của báo cáo đã sửa theo: bảng 5.1 thêm bốn dòng, nói rõ dùng chương trình nào,
thêm đoạn thử bỏ khoá, thêm giới hạn "nhân viên vẫn biết giá nhập".

### Chốt phần 4

| | Việc |
|---|---|
| ✅ | Đếm lại số dòng code cho Bảng 4.3 |
| ✅ | Chạy lại đủ 117 test: 117/117 đạt |
| ✅ | Cập nhật `design/diagram/README.md` theo các hình mới |
| ✅ | Biên dịch lại báo cáo: 115 trang, không chỗ nào tràn lề (sau lần soát cuối còn 112 trang, xem bảng cuối file) |

## Phần 5 – Tài liệu dự án

| | File | Vấn đề | Đã làm |
|---|---|---|---|
| ✅ | `README.md` (mới) | Gốc dự án chưa có file nào chỉ đường | Cách chạy, đọc file nào trước, trong thư mục có gì, ba điều phải nhớ khi sửa code |
| ✅ | `design/GIAI_THICH_NGHIEP_VU.md` (mới) | Chưa có file giải thích nghiệp vụ cho người mới | Xem phần 4, mục "Theo yêu cầu của bạn" |
| ✅ | `design/NGHIEP_VU.md` | Nhiều chỗ tả code cũ | Sửa theo code hiện tại, thêm INV-18, 19, 20, mục 6.25, kịch bản R21–R27 |
| ✅ | `design/BAO_MAT.md` | Ghi 15 hạn chế, phần lớn đã sửa xong nên đọc vào là trả lời sai | Viết lại: cách nói trong 1–2 phút, từng thứ được bảo vệ thế nào, đã sửa gì, còn gì, 15 câu phản biện |
| ✅ | `design/RA_SOAT_BAO_MAT.md` | File của bạn, chụp hiện trạng ngày 23/12 | Giữ nguyên nội dung, chỉ thêm bảng trạng thái 14 mục ở đầu file |
| ✅ | `design/decisions.md` | Dừng ở D26, vài dòng ghi "không dùng JWT, không dùng Java 25" trong khi đang dùng | Ghi chú lại các dòng đó, thêm **D27–D37** (đều có "đã cân nhắc cách nào, vì sao bỏ") |
| ✅ | `design/frontendInstruction.md` | Cả file tả dự án cũ: đăng nhập bằng form, CSRF, thư viện tải từ mạng | Viết lại: 57 API với JSON lấy từ app thật, bảng mã lỗi đủ, 11 chỗ dễ làm sai |
| ✅ | `REFACTOR.md` | Trạng thái, danh sách việc cần làm đều đã cũ | Cập nhật, ghi chú những quyết định về sau đổi khác, viết lại "Việc tiếp theo" |
| ✅ | `design/diagram/README.md` | Thiếu các hình mới | Cập nhật |
| ✅ | `tools/README.md` (mới) | | Cách chạy hai chương trình tự thử, cách tự thử bỏ khoá |
| ✅ | Chú thích trong code giao diện | Dẫn tới "mục 7 #3" không còn trong tài liệu | Sửa lại 14 chỗ |

Đã kiểm tra: mọi đường dẫn giữa các file tài liệu đều mở được, các bảng không lệch cột.

## Phần 6 – Bộ học phản biện `E:\trabai\hoc-phanbien`

Làm sau khi phần 1–5 đã xong (theo yêu cầu của bạn). Bộ học viết theo code ngày 22/12, còn code đã đổi nhiều ở đợt sửa 25–26/12, nên có hai việc:
**thêm phần nghiệp vụ** cho người mới, và **sửa các chỗ đã lỗi thời**.

| | Nhóm bài | Đã làm gì |
|---|---|---|
| ✅ | **N1, N2, N3** (mới, "ngày 0") | Nghiệp vụ từ đầu: trang nào nối trang nào, bấm gì thì bảng nào đổi, một ngày ở quán bằng số thật, vì sao thiết kế như vậy. Kèm database `lab/mot-ngay-o-quan.sql` để tự xem |
| ✅ | **B4–B9** (tài khoản, sản phẩm, bán hàng, kho, báo cáo) | Mỗi bài thêm mục 0 "Nói đơn giản trước": bấm gì, bảng nào đổi, trang khác thấy gì. Sửa chỗ lỗi thời (bảng dưới) |
| ✅ | **B1–B3, B10–B14** (khảo sát, yêu cầu, use case, database, kiến trúc, biểu đồ, kiểm thử) | Mỗi bài thêm mục 0 "Nói đơn giản trước": mỗi chuyện khổ của quán được gỡ ở trang nào, ghi vào bảng nào, ai được làm. Đổi hết số liệu cũ. Chạy lại thử nghiệm sao lưu rồi khôi phục: đủ 13 bảng, ảnh không đổi |
| ✅ | **B15–B20** (Spring Boot, bảo mật web, database trong code, Java, hai bài ngẫu hứng) | Mỗi bài thêm mục 0 kể bằng chuyện ở quán. B16 có thêm tình huống chạy chương trình đóng vai người xấu. B19 giải thích mấy chữ hay bị hỏi (GET, POST, cookie, HTTPS, XSS…) bằng ví dụ thường ngày. B20 có đoạn "kể đồ án trong một phút", bảng "nghe câu này thì hội đồng đang muốn biết gì", và danh sách việc phải làm trước ngày bảo vệ |
| ✅ | Trang Lộ trình, trang Hướng dẫn, `KE-HOACH-THIET-KE.md` | Cập nhật số liệu, chỉ chỗ đọc nghiệp vụ. Trên điện thoại, tên cột dài từng đè lên chữ bên cạnh ở B7, B15, B20, đã sửa |
| ✅ | Thử lại toàn bộ | Mở cả 23 bài bằng trình duyệt thật, gõ đủ 96 bước của 20 tình huống: không lỗi. Bản trên máy bạn giống hệt bản đã thử |

Tổng cộng bộ học có **23 bài, 509 thẻ vấn đáp, 353 câu trắc nghiệm, 20 tình huống**. Tiến độ bạn đã học vẫn còn: chỉ 1 thẻ vấn đáp và 14 câu trắc nghiệm phải đổi cả câu hỏi vì câu cũ không còn đúng. Thẻ đã đánh dấu "Thuộc" mà câu trả lời vừa đổi thì vẫn hiện là "Thuộc", nên xem bảng bên dưới để ôn lại.

Những câu trả lời trong bộ học **trước đây sai hoặc đã cũ**, nay đã sửa. Nếu bạn đã học thuộc bản cũ thì xem lại các câu này:

| Bài | Câu cũ | Câu đúng |
|---|---|---|
| B4 | Chưa giới hạn số lần đăng nhập sai; sai PIN đếm theo máy, khoá 5 phút | Sai 5 lần là khoá, lâu dần 5 phút → 24 giờ. PIN đếm theo người bị dò, mật khẩu đếm theo SĐT + máy |
| B4 | Cookie `SameSite=Lax`, ghi nhớ 7 ngày | `SameSite=Strict`; mỗi lần dùng thêm 7 ngày, tối đa 30 ngày; đổi mật khẩu thì máy khác bị thoát |
| B5 | Tìm "điện" phải gõ chữ "đ" | Gõ `dien`, `den led` vẫn ra hàng |
| B5 | Nút Hiện mở cả cột giá nhập | Bấm món nào hiện món đó; có thêm nút Hiện hết |
| B7 | Khoá dòng đơn là đủ để hai người thu nợ không đè tiền nhau | Chưa đủ. Phải gửi kèm số cũ đang thấy trên màn hình |
| B9 | Ngưỡng không phải nộp thuế của hộ kinh doanh là **500 triệu**/năm nên mẫu S1a có thể sai | Ngưỡng đã nâng lên **1 tỷ**/năm (Nghị định 141/2026/NĐ-CP ngày 29/4/2026), nên mẫu S1a khớp với lời quán "dưới 1 tỷ" |
| B2 | Nhật ký có 26 quyết định; app có 7 màn hình | 37 quyết định (D01–D37); 8 trang |
| B10, B11 | 12 bảng, file `V0001`–`V0005`; thêm cột mới thì tạo `V0006` | 13 bảng, 21 CHECK, `V0001`–`V0008`; file kế tiếp là `V0009` |
| B12 | Mất mạng thì không bán được, phải ghi sổ tạm | Tuỳ cách cài. Đặt máy ở quán thì mất Internet quầy vẫn bán bình thường; thuê máy chủ thì mới phải ghi sổ tạm |
| B13 | Biểu đồ hoạt động chưa đúng ký hiệu UML; có 3 làn bơi; "em sẽ sửa" quan hệ phiếu nhập – nhà phân phối | Hình vẽ lại đã đúng chấm đen, vòng tròn đôi, điều kiện trong ngoặc vuông. Không chia làn bơi mà tô màu: trắng là người làm, xám là máy làm. Quan hệ kia đã sửa từ 19/12 |
| B14 | 44 ca kiểm thử / 10 lớp; chưa có test nhập hàng, kiểm kê; còn 39 ô kết quả trống | 117 ca / 18 lớp, có cả nhập hàng, kiểm kê, thêm hai chương trình tự thử; còn 21 ô trống |
| B15 | Trang Swagger mở sẵn; còn một chỗ dùng `@Autowired` | Swagger tắt sẵn, muốn xem thì bật trong `.env`; không còn `@Autowired` nào |
| B16 | Trong token có số điện thoại, vai trò; cookie `SameSite=Lax`; 54 API | Trong token chỉ có mã tài khoản và số phiên bản; cookie `SameSite=Strict`; 57 API |
| B17 | Một chỗ ghi riêng (`REQUIRES_NEW`), migration tới `V0005` | Hai chỗ (nhật ký lỗi, và ghi lại việc bị khoá vì gõ sai); migration tới `V0008` |
| B19 | Bấm lưu hai lần có thể ra hai đơn; mất Internet là giao diện không tải được | Mỗi giỏ một mã nên chỉ ra một đơn; thư viện đặt sẵn trong dự án, có thêm CSP chặn mã lạ |
| B20 | Năm đóng góp chính; 44 ca kiểm thử chưa chạy lại; 26 quyết định | Sáu giải pháp như Chương 5; 117 ca (bạn phải tự chạy lại trên máy mình); 37 quyết định |
| B14 | Hạn chế: "chưa giới hạn số lần đăng nhập sai" | Đã làm rồi, đừng nói câu này nữa. Hạn chế thật bây giờ: chưa có xác thực hai lớp, khởi động lại máy chủ thì phải đăng nhập lại, Spring Boot 4.0 hết hỗ trợ cuối năm 2026 |

Từ dòng B9 (ngưỡng thuế) ở bảng trên, mình thêm luôn một câu vào báo cáo mục 3.5 và một câu ở cuối mục góp ý Chương 2 (kèm tài liệu tham khảo [4]), và cập nhật D05 trong `decisions.md`.

Lúc sửa B13 mình thấy báo cáo mục 5.1 có tiêu đề nhỏ "Mỗi **lần bấm lưu** có một mã riêng", nhưng đoạn văn ngay dưới lại nói mã đó là của **giỏ hàng**. Viết như tiêu đề thì dễ bị hỏi vặn:
"mỗi lần bấm một mã thì bấm lại làm sao nhận ra?". Đã sửa thành "Mỗi giỏ hàng có một mã riêng", và giải thích rõ hơn ở mục 4.2.2.

Lúc soát lại lần cuối, mình thấy `NGHIEP_VU.md` mục 6.6 còn ghi "nhân viên vẫn thấy giá nhập", trong khi trang Sản phẩm đã ẩn cột đó với nhân viên (họ chỉ thấy giá nhập lúc lập phiếu nhập). Đã sửa câu này cho khớp với app.

---

## Việc bạn phải tự làm

| | Việc |
|---|---|
| 👤 | **Làm trước tiên:** sao lưu database và chạy câu kiểm tra ở mục "Trước khi chạy bản mới lần đầu" (Phần 2) |
| 👤 | Chạy lại `.\mvnw.cmd test` trên máy bạn, phải ra `Tests run: 117, Failures: 0, Errors: 0`. Con số 117 trong báo cáo hiện là lần chạy ở máy khác |
| 👤 | Xem lại các chỗ đã sửa bằng `git diff`, rồi tự commit. Mình không commit gì |
| 👤 | Tự chạy hai chương trình trong `tools/` ít nhất một lần, và tự thử **bỏ khoá** theo `tools/README.md`. Báo cáo mục 5.1 có kể việc này nên thầy cô có thể bảo làm lại |
| 👤 | Báo cáo: 21 ô kết quả kiểm thử tay ở Chương 4, các ô kết quả test ở Phụ lục B, học hàm GVHD, ngày phỏng vấn, tên ngành (tìm chữ `TODO(SV)` trong các file .tex). Ảnh chụp màn hình mình đã chụp đủ |
| 👤 | In thử hoá đơn trên một máy in thật, máy nào cũng được, rồi ghi kết quả vào các ca IN-01 tới IN-05 |
| 👤 | Hỏi thầy hướng dẫn xem trường có yêu cầu ghi việc dùng AI trong báo cáo không |
| 👤 | Sát ngày bảo vệ, tra lại quy định thuế hộ kinh doanh (riêng nửa đầu năm 2026 đã đổi hai lần, xem bài B9) |
| 👤 | Xoá mấy file tạm mình để lại trong `backend/target` khi chép (`chuyen.tgz`, `hoc.tgz`, `hocpb.tgz`, `diagram.tgz`, `may.txt`). Gõ `.\mvnw.cmd clean` là sạch luôn, vì `target` chỉ chứa file sinh ra lúc biên dịch |

### Lỗi tìm thêm lúc soát lại lần cuối (26/12/2026)

| | Vấn đề | Sửa thế nào |
|---|---|---|
| ✅ | Câu SQL kiểm tra trước khi nâng cấp (Phần 2) còn thiếu: chưa xét đơn 0 đồng ghi "chưa trả", thành tiền từng món, dòng sổ kho bằng 0, và hai mã hàng chỉ khác nhau chữ d / đ | Viết lại đủ các trường hợp. Đã gài thử 7 loại dữ liệu sai vào một database bản cũ: câu mới bắt được cả 7, câu cũ chỉ bắt được 2. Sửa hết dữ liệu sai thì `V0006`–`V0008` chạy qua bình thường |
| ✅ | Báo cáo có nhiều trang trống gần nửa trang trở lên, ví dụ trang mở đầu mục 2.2 và mục 4.2.2, vì hình bị ghim cứng một chỗ, không vừa thì nhảy sang trang sau | Cho hình tự nằm ở đầu trang, cuối trang hoặc giữa chữ, chỗ nào vừa thì đặt; chữ dồn lên lấp chỗ trống. Hình không chạy sang mục khác. Hình nào cần ghim đúng một chỗ thì dùng `\hinhvecodinh` thay cho `\hinhve` |
| ✅ | Hình 2.9 (xử lý xác nhận đơn) | Đưa lên trước bảng đặc tả: nhìn hình trước, đọc từng bước sau |
| ✅ | Bảng: dấu của chữ hoa (Ả, Đ) chạm vạch kẻ; cột hẹp căn đều hai bên nên chữ bị giãn cách; tên nhóm nằm trơ ở cuối trang; bảng 4.2 và B.2 nhảy cả bảng sang trang sau | Thêm 3pt mỗi dòng; cột hẹp dồn chữ về bên trái (kiểu cột `P` trong `DoAn.tex`); tên nhóm luôn đi cùng dòng đầu của nhóm; bảng 4.2 và B.2 tự ngắt trang |
| ✅ | Biên dịch lại báo cáo | 112 trang (trước là 115), không chỗ nào tràn lề, không có dấu `??`. Những trang còn trống nhiều chỉ là trang cuối chương, cuối danh mục và trang ghi chữ "Phụ lục" |

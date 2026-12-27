# Giao diện và API: tài liệu cho người làm tiếp

> Đọc file này khi muốn sửa giao diện, viết giao diện mới (app điện thoại chẳng hạn), hoặc cần biết một API nhận gì, trả gì.
> Chưa hiểu app làm gì thì đọc `GIAI_THICH_NGHIEP_VU.md` trước.
>
> **Viết lại 26/12/2026 cho khớp code trong `E:\thesis`.** Các đoạn JSON là câu trả lời thật của app chạy ở chế độ demo.
> Bản cũ của file này tả dự án gốc `E:\DoAnTotNghiepWeb` (đăng nhập bằng form, CSRF token), xem lại bằng `git log -p` nếu cần.
> Số mục giữ như cũ vì chú thích trong code có dẫn tới ("xem mục 4.7…").

---

## 0. Đọc nhanh

1. Giao diện là HTML + Bootstrap 5 + JavaScript thuần trong thư mục `frontend/`, **không có bước build**. Sửa file xong tải lại trang là thấy.
2. Trang và API nằm chung một địa chỉ (`http://localhost:8080`), do cùng một chương trình Spring Boot phục vụ.
3. Mọi lần gọi API đi qua `js/api.js`. Nó tự gắn vé đăng nhập, tự đổi vé khi hết hạn, tự đổi lỗi của máy chủ thành lỗi JavaScript.
4. Lỗi luôn có `detail` (câu tiếng Việt để hiện cho người dùng) và `code` (mã để code xử lý riêng).
5. Dùng được trên điện thoại rộng 360 px là **bắt buộc**. Người dùng chính là bố mẹ lớn tuổi: chữ to, nút to, ít bước.
6. Trước khi sửa, đọc mục 8: những chỗ từng sai và dễ sai lại.

---

## 1. Chạy thử

```powershell
cd E:\thesis\backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"
```

Mở http://localhost:8080. Trang đăng nhập ở chế độ demo có nút **Tài khoản dùng thử** để điền nhanh:

| SĐT | Mật khẩu | PIN | Vai trò | Dùng để thử |
|---|---|---|---|---|
| 0900000002 | `me123` | 2222 | CHỦ (Mẹ) | Toàn bộ nghiệp vụ và báo cáo |
| 0900000001 | `bo123` | 1111 | CHỦ (Bố) | Đổi người bằng PIN |
| 0900000003 | `con123` | 3333 | CHỦ (Con gái) | |
| 0900000004 | `nhanvien123` | 4444 | NHÂN VIÊN | Bị chặn báo cáo, huỷ đơn, kiểm kê, sửa sản phẩm |
| 0900000000 | `admin123` | không có | ADMIN | Chỉ quản lý tài khoản |

Dữ liệu mẫu: 47 sản phẩm, 7 nhóm hàng, khoảng 145 đơn trong 60 ngày gần nhất, có đơn còn nợ, đơn đã huỷ, hàng sắp hết, hàng chưa bán lần nào.

- Lỡ sửa hỏng dữ liệu demo: xoá database `qlbh_thesis_demo` rồi chạy lại, app tự tạo mới.
- Muốn xem danh sách API có nút bấm thử: đặt `SWAGGER_ENABLED=true` trong `backend/.env`, chạy lại, mở http://localhost:8080/swagger-ui.html.
- Muốn thử trên điện thoại thật: cùng mạng Wi-Fi, mở `http://<địa chỉ máy tính>:8080` (xem địa chỉ bằng lệnh `ipconfig`).

## 1A. Nếu muốn viết giao diện mới bằng công nghệ khác

Được, API không phụ thuộc giao diện (quyết định D19). Giữ ba điều:

1. **Đặt chung địa chỉ với backend.** Máy chủ không cho trang ở địa chỉ khác gọi API (không mở CORS), và cookie đăng nhập đặt `SameSite=Strict` nên tên miền khác thì trình duyệt không gửi.
   Lúc lập trình bằng Vite (chạy ở cổng 5173 chẳng hạn) thì cấu hình proxy chuyển `/api` sang `http://localhost:8080`.
2. **Build ra file tĩnh**, đặt vào thư mục `frontend/` hoặc trỏ `FRONTEND_DIR` tới chỗ đó.
3. **Không viết script thẳng trong trang, không tải thư viện từ ngoài.** Máy chủ gửi header CSP chỉ cho chạy file `.js` cùng địa chỉ, thứ khác bị trình duyệt chặn.

---

## 2. Các file giao diện

| Trang | JavaScript riêng | Làm gì |
|---|---|---|
| `login.html` | `login.js` | Đăng nhập; ở chế độ demo hiện danh sách tài khoản thử |
| `index.html` | `sale.js` | Bán hàng: tìm món, giỏ hàng, thanh toán |
| `products.html` | `products.js` | Sản phẩm, nhóm hàng, nhà phân phối, ảnh |
| `inventory.html` | `inventory.js` | Hàng sắp hết, nhập hàng, kiểm kê, sổ kho |
| `orders.html` | `orders.js` | Tra đơn, chi tiết đơn, thu nợ, sửa số đã trả, huỷ đơn |
| `reports.html` | `reports.js`, `activity.js` | Doanh thu, bán chạy, bán chậm, lợi nhuận, nhật ký thao tác |
| `admin.html` | `admin.js`, `admin-errors.js`, `activity.js` | Tài khoản, nhật ký lỗi, nhật ký tài khoản |
| `invoice.html` | `invoice.js`, `css/invoice.css` | Trang để in hoá đơn |

Dùng chung cho mọi trang:

| File | Có gì |
|---|---|
| `js/api.js` | `Api.get / post / put / patch / del(url, body)`, `Api.upload` (gửi file), `Api.blob` (tải ảnh), `Api.download` (tải Excel), `Api.logout`, `Api.money(45000)` → `45.000 đ`, `Api.qty(45.5)` → `45,5` |
| `js/ui.js` | `Ui.esc` (chống mã độc trong dữ liệu), `Ui.toast` (thông báo góc màn hình), `Ui.confirmModal` (hộp hỏi lại), `Ui.checkMoney` / `Ui.checkQty` (kiểm tra ô số), `Ui.moneyToWords` (đọc số tiền thành chữ), `Ui.newRequestId` (mã lần bấm lưu), nhãn và màu của các trạng thái |
| `js/layout.js` | Thanh menu, "Đang bán: …", đổi người bằng PIN, đổi mật khẩu; đưa về đúng trang nếu vai trò không được vào |
| `css/app.css` | Cỡ chữ 18px, nút cao từ 44px, bảng chuyển thành thẻ trên điện thoại, lớp ẩn theo vai trò |
| `assets/vendor/` | Bootstrap 5.3.3, Bootstrap Icons 1.11.3, Chart.js 4.4.4, phông Be Vietnam Pro. Đặt sẵn, không tải từ mạng |

**Khung của một trang mới:**

```html
<link href="/assets/vendor/bootstrap-5.3.3/bootstrap.min.css" rel="stylesheet">
<link href="/css/app.css" rel="stylesheet">
...
<nav id="app-nav" data-active="orders"></nav>   <!-- layout.js vẽ menu vào đây; data-active = mục đang sáng -->
...
<script src="/assets/vendor/bootstrap-5.3.3/bootstrap.bundle.min.js"></script>
<script src="/js/api.js"></script>
<script src="/js/ui.js"></script>
<script src="/js/layout.js"></script>
<script src="/js/ten-trang.js"></script>
```

Thêm mục vào menu: sửa danh sách `BUSINESS_PAGES` đầu file `js/layout.js`. Cho phép gọi API mới: sửa `config/SecurityConfig.java`.

---

## 3. Quy ước chung

### 3.1. Dữ liệu

| Loại | Trong JSON | Hiển thị |
|---|---|---|
| Tiền | Số nguyên: `45000`. Không gửi dấu chấm, không gửi chữ "đ" | `45.000 đ` |
| Số lượng | Số, tối đa 2 chữ số lẻ: `45.5` | `45,5` |
| Ngày gửi lên | `2026-12-26` | |
| Ngày giờ nhận về | `"2026-12-26T08:33:58"`, là giờ Việt Nam | `08:33 26/12/2026` |
| Mã trạng thái | Chữ IN HOA tiếng Anh: `PARTIAL` | Đổi sang tiếng Việt theo mục 3.3 |
| Id tài khoản | Chuỗi UUID: `"00000000-0000-0000-0000-000000000002"` | Đừng dùng `Number(...)` |
| Id sản phẩm, đơn hàng… | Số | |

### 3.2. Lỗi

Mọi lỗi có cùng một dạng:

```json
{
  "status": 409, "title": "Conflict", "instance": "/api/orders",
  "code": "INSUFFICIENT_STOCK",
  "detail": "Không đủ hàng trong kho",
  "details": [ { "productId": 1, "productName": "Ống nhựa PPR D20 (4m)", "requested": 99999, "available": 81 } ],
  "traceId": "b23682e3"
}
```

`Api.*` ném lỗi này ra thành một `Error` có `e.status`, `e.code`, `e.message` (chính là `detail`), `e.details`:

```js
try {
  await Api.post('/api/orders', body);
} catch (e) {
  if (e.code === 'INSUFFICIENT_STOCK') moBangThieuHang(e.details);
  else Ui.toast(Ui.errorMessage(e), 'danger');
}
```

**Nhóm đăng nhập, quyền**

| HTTP | `code` | Khi nào | Giao diện làm gì |
|---|---|---|---|
| 401 | `UNAUTHORIZED` | Chưa đăng nhập, vé hết hạn hoặc không hợp lệ | `api.js` tự đổi vé rồi gọi lại một lần; không được thì về trang đăng nhập |
| 401 | `REFRESH_INVALID` | Phiên đã hết (7 ngày không dùng, quá 30 ngày, đổi mật khẩu ở máy khác) | Về trang đăng nhập |
| 401 | `BAD_CREDENTIALS` | Sai SĐT hoặc mật khẩu | Hiện câu báo |
| 401 | `ACCOUNT_DISABLED` | Tài khoản vừa bị khoá | `api.js` tự về `/login.html?disabled` |
| 429 | `LOGIN_BLOCKED`, `PIN_BLOCKED`, `PASSWORD_CHECK_BLOCKED` | Gõ sai quá nhiều lần | Hiện `detail`, trong đó có ghi phải chờ bao lâu |
| 403 | `FORBIDDEN` | Không đủ quyền | Nên ẩn sẵn chức năng theo vai trò (mục 7) |
| 403 | `PIN_INVALID` | Đổi người, PIN sai | "PIN không đúng" |
| 403 | `PAYMENT_DECREASE_FORBIDDEN` | Nhân viên sửa giảm số khách đã trả | Hiện câu báo |

**Nhóm nhập sai**

| HTTP | `code` | Khi nào |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Thiếu hoặc sai trường. `details` = `{"items[0].quantity": "phải lớn hơn 0"}`, `detail` = "Dòng 1 – Số lượng: phải lớn hơn 0" |
| 400 | `INVALID_FORMAT`, `INVALID_PARAM`, `MISSING_PARAM` | JSON hỏng, chữ vào ô số, tham số trên địa chỉ sai hoặc thiếu |
| 400 | `VALUE_OUT_OF_RANGE` | Số quá lớn so với cột trong database |
| 400 | `INVALID_DISCOUNT`, `INVALID_PAYMENT` | Giảm giá lớn hơn tiền hàng; khách trả nhiều hơn tổng đơn |
| 400 | `REASON_REQUIRED` | Chủ sửa giảm số đã trả mà không ghi lý do |
| 400 | `NO_CHANGE` | Kiểm kê mà số đếm được bằng số trong máy |
| 400 | `ORDER_TOO_LARGE`, `RECEIPT_TOO_LARGE`, `STOCK_OUT_OF_RANGE` | Tổng quá 1.000 tỷ, tồn quá 1 tỷ. Thường do gõ thừa số 0 |
| 400 | `INVALID_RANGE`, `RANGE_TOO_LARGE`, `INVALID_LIMIT`, `INVALID_DAYS` | Khoảng ngày ngược, quá 366 ngày, tham số báo cáo ngoài giới hạn |
| 400 | `PHONE_TAKEN`, `SELLER_NAME_TAKEN`, `PASSWORD_WEAK`, `PIN_WEAK`, `PIN_REQUIRED`, `PIN_NOT_ALLOWED`, `WRONG_PASSWORD` | Tạo tài khoản, đổi mật khẩu, đổi PIN |
| 400 | `ROLE_CHANGE_NOT_ALLOWED`, `CANNOT_DEACTIVATE_SELF`, `LAST_ADMIN` | Luật quản lý tài khoản |
| 400 | `NO_SELLER` | Tài khoản không gắn với người bán nào |
| 400 | `IMAGE_EMPTY`, `IMAGE_INVALID` | File rỗng, không phải ảnh JPG / PNG / WEBP |
| 413 | `IMAGE_TOO_LARGE`, `REQUEST_TOO_LARGE` | Ảnh quá 1 MB; gói gửi lên quá 1 MB |
| 404 | `NOT_FOUND` | Không tìm thấy |
| 405, 415 | `METHOD_NOT_ALLOWED`, `UNSUPPORTED_MEDIA_TYPE` | Gọi sai cách, thường là lỗi của người viết code |

**Nhóm số liệu đã đổi, đang được dùng**

| HTTP | `code` | Khi nào | Giao diện làm gì |
|---|---|---|---|
| 409 | `INSUFFICIENT_STOCK` | Thiếu hàng lúc lưu đơn | Hiện bảng Cần / Còn, nút **Vẫn bán** (mục 5.1) |
| 409 | `CONCURRENT_UPDATE` | Số trên màn hình đã cũ, có người vừa đổi | Tải lại số mới cho người dùng xem. **Không** tự gửi lại |
| 409 | `ORDER_ALREADY_SAVED`, `RECEIPT_ALREADY_SAVED` | Lần bấm trước đã lưu, sau đó lại sửa giỏ | Hỏi người dùng: đơn khác hay xem lại đơn cũ |
| 409 | `DUPLICATE_REQUEST` | Hai yêu cầu cùng mã tới đúng một lúc | Hiện câu báo |
| 400 | `ORDER_CANCELLED` | Thao tác trên đơn đã huỷ | Tải lại đơn |
| 400 | `PRODUCT_INACTIVE`, `SUPPLIER_INACTIVE`, `CATEGORY_INACTIVE` | Chọn thứ vừa bị ẩn | Hiện câu báo, tải lại danh sách |
| 409 | `CATEGORY_IN_USE` | Ẩn nhóm còn sản phẩm. Có `details.productCount` | Hiện câu báo |
| 409 | `CATEGORY_NAME_TAKEN`, `SUPPLIER_NAME_TAKEN`, `PRODUCT_CODE_TAKEN` | Trùng tên, trùng mã | Báo ở ô tương ứng |
| 409 | `DATA_CONFLICT`, `DATA_IN_USE` | Trùng hoặc vướng dữ liệu khác, bắt được ở tầng database | Hiện câu báo |

**Lỗi bất ngờ:** 500 `INTERNAL_ERROR`. `detail` đã có sẵn mã `E-XXXXXX` để người dùng đọc cho quản trị viên.

**Mất mạng:** `api.js` tự tạo lỗi có `code = "NETWORK_ERROR"`, không phải của máy chủ.

### 3.3. Bảng đổi mã sang tiếng Việt

| Mã | Tiếng Việt |
|---|---|
| `stockStatus`: `IN_STOCK` / `LOW` / `OUT` | Còn hàng (xanh) / Sắp hết (vàng) / Hết hàng (đỏ) |
| `paymentMethod`: `CASH` / `TRANSFER` | Tiền mặt / Chuyển khoản |
| `paymentStatus`: `PAID` / `PARTIAL` / `UNPAID` | Đã trả đủ / Đặt cọc – còn nợ / Chưa trả (nợ) |
| `status` của đơn: `COMPLETED` / `CANCELLED` | Hoàn thành / Đã huỷ |
| `type` của sổ kho: `OPENING` / `SALE` / `CANCEL_SALE` / `RECEIPT` / `ADJUSTMENT` | Tồn đầu / Bán hàng / Huỷ đơn (hoàn kho) / Nhập hàng / Kiểm kê |
| `role`: `ADMIN` / `OWNER` / `STAFF` | Quản trị viên / Chủ cửa hàng / Nhân viên |
| `rankBy`: `QUANTITY` / `REVENUE` | Theo số lượng / Theo doanh thu |

Trong code dùng sẵn `Ui.stockBadge(p.stockStatus)`, `Ui.paymentStatusBadge(...)`, `Ui.roleLabel(...)`…, đừng viết lại bảng này.

---

## 4. Danh sách API (57)

Cột **Ai**: C = CHỦ, N = NHÂN VIÊN, A = ADMIN, ai cũng được = chưa đăng nhập cũng gọi được. Gọi khi không đủ quyền thì nhận 403.

### 4.1. Đăng nhập, phiên

| Cách gọi | Địa chỉ | Ai | Gửi lên → nhận về |
|---|---|---|---|
| `POST` | `/api/auth/login` | ai cũng được | `{"phone","password","rememberMe"}` → `{"access_token"}` và cookie `refresh_token` |
| `POST` | `/api/auth/refresh` | ai cũng được (cần cookie) | → `{"access_token"}` mới |
| `POST` | `/api/auth/logout` | ai cũng được | Xoá phiên của máy này |
| `GET` | `/api/auth/demo-accounts` | ai cũng được | Danh sách tài khoản thử. Không chạy demo thì trả `[]` |
| `GET` | `/api/auth/me` | C N A | Người đang dùng |
| `POST` | `/api/auth/me/password` | C N A | `{"currentPassword","newPassword"}` → `{"access_token"}` mới. Mọi máy khác của tài khoản này bị thoát |
| `POST` | `/api/auth/me/pin` | C N | `{"currentPassword","newPin"}` → `{"access_token"}` mới |

`GET /api/auth/me` trả về:

```json
{ "userId": "00000000-0000-0000-0000-000000000002", "phone": "0900000002", "displayName": "Mẹ", "role": "OWNER", "sellerId": 2 }
```

Vé (`access_token`) sống 15 phút, gửi kèm mỗi yêu cầu ở header `Authorization: Bearer <vé>`. `api.js` lưu vé trong `sessionStorage` và tự lo việc này. Nhớ **lưu vé mới** sau khi đổi mật khẩu, đổi PIN, đổi người:
`Api.setToken(res.access_token)`.

### 4.2. Đổi người bằng PIN

| Cách gọi | Địa chỉ | Ai | Gửi lên → nhận về |
|---|---|---|---|
| `GET` | `/api/auth/switchable-users` | C N A | `[{"userId","displayName","role"}]`, không có ADMIN, người bị khoá, người chưa có PIN |
| `POST` | `/api/auth/switch` | C N A | `{"userId","pin"}` → `{"access_token","me"}` của người mới |

Đổi xong thì lưu vé mới rồi tải lại trang. PIN sai → `PIN_INVALID`. Sai 5 lần → `PIN_BLOCKED`, khoá PIN của **người đó** ở mọi máy.

### 4.3. Nhóm hàng

| Cách gọi | Địa chỉ | Ai | Ghi chú |
|---|---|---|---|
| `GET` | `/api/categories` | C N | `[{"id":3,"name":"Bếp từ","active":true}]`. Thêm `?includeInactive=true` để lấy cả nhóm đã ẩn |
| `POST` | `/api/categories` | C | `{"name":"Sơn"}` → 201 |
| `PUT` | `/api/categories/{id}` | C | `{"name":"Sơn nước"}` |
| `DELETE` | `/api/categories/{id}` | C | **Ẩn**, không xoá thật. Còn sản phẩm đang bán → `CATEGORY_IN_USE` |
| `POST` | `/api/categories/{id}/restore` | C | Hiện lại |

### 4.4. Nhà phân phối

| Cách gọi | Địa chỉ | Ai | Ghi chú |
|---|---|---|---|
| `GET` | `/api/suppliers` | C N | `[{"id","name","phone","address","note","active"}]`, cũng có `?includeInactive=true` |
| `POST` | `/api/suppliers` | C | Chỉ `name` bắt buộc → 201 |
| `PUT` | `/api/suppliers/{id}` | C | Như trên |
| `DELETE` | `/api/suppliers/{id}` | C | Ngừng hợp tác, trả `{"productCount":13}` = số sản phẩm vẫn mang tên nhà phân phối này |
| `POST` | `/api/suppliers/{id}/restore` | C | Hợp tác lại |

### 4.5. Sản phẩm

| Cách gọi | Địa chỉ | Ai | Ghi chú |
|---|---|---|---|
| `GET` | `/api/products?q=ong&categoryId=1` | C N | Tìm theo tên hoặc mã, không phân biệt hoa thường, dấu, "đ" với "d". `includeInactive=true` để lấy cả món đã ngừng |
| `GET` | `/api/products/{id}` | C N | Một sản phẩm |
| `POST` | `/api/products` | C | Thêm → 201 |
| `PUT` | `/api/products/{id}` | C | Sửa. **Không** sửa được tồn |
| `DELETE` | `/api/products/{id}` | C | Ngừng kinh doanh → 204 |
| `POST` | `/api/products/{id}/restore` | C | Kinh doanh lại |
| `GET` | `/api/products/{id}/image?v=…` | C N | Ảnh. Phải có vé nên tải bằng `Api.blob()`, không đặt thẳng vào `<img src>` được |
| `POST` | `/api/products/{id}/image` | C | Gửi file, trường tên `file`. Dùng `Api.upload` |
| `DELETE` | `/api/products/{id}/image` | C | Bỏ ảnh → 204 |

Một sản phẩm:

```json
{
  "id": 1, "code": "SP001", "name": "Ống nhựa PPR D20 (4m)",
  "categoryId": 1, "categoryName": "Điện nước", "supplierId": 1, "supplierName": "NPP Điện nước A (demo)",
  "unit": "cây", "salePrice": 45000, "costPrice": 33000,
  "stockQty": 86, "lowStockThreshold": 20, "stockStatus": "IN_STOCK",
  "active": true, "categoryActive": true, "supplierActive": true, "imageVersion": null
}
```

- `imageVersion`: `null` là chưa có ảnh; có số thì gắn vào `?v=` của địa chỉ ảnh, để khi đổi ảnh trình duyệt không hiện lại ảnh cũ.
- `costPrice` có trong câu trả lời cho cả nhân viên, vì họ cần khi lập phiếu nhập. Giao diện ẩn cột này ở trang Sản phẩm.

Gửi lên khi thêm, sửa:

```json
{
  "code": "SP100",              // không bắt buộc, không được trùng
  "name": "Vòi sen tắm",        // bắt buộc
  "categoryId": 6,              // bắt buộc
  "supplierId": 2,              // không bắt buộc
  "unit": "bộ",                 // bắt buộc
  "salePrice": 950000,          // bắt buộc, từ 0 trở lên
  "costPrice": 700000,          // bắt buộc, từ 0 trở lên
  "lowStockThreshold": 3,       // mặc định 0
  "initialStock": 10,           // CHỈ khi thêm mới: tồn đầu kỳ
  "expectedSalePrice": 900000,  // CHỈ khi sửa: giá bán đang hiện lúc mở form
  "expectedCostPrice": 650000   // CHỈ khi sửa: giá nhập đang hiện lúc mở form
}
```

Hai trường `expected…` khác với giá trong database → 409 `CONCURRENT_UPDATE`. Lưu thông tin sản phẩm trước, gửi ảnh sau: ảnh lỗi thì thông tin vừa lưu vẫn còn.

### 4.6. Người bán

| Cách gọi | Địa chỉ | Ai | Ghi chú |
|---|---|---|---|
| `GET` | `/api/sellers` | C N | `[{"id":1,"name":"Bố","active":true}]`, chỉ người đang làm. Dùng cho ô lọc ở trang Đơn hàng |
| `POST`, `PUT` | `/api/sellers`, `/api/sellers/{id}` | C | Có nhưng giao diện không dùng: người bán tự sinh khi ADMIN tạo tài khoản |

### 4.7. Đơn hàng

| Cách gọi | Địa chỉ | Ai | Ghi chú |
|---|---|---|---|
| `POST` | `/api/orders` | C N | Lưu đơn và trừ kho → 201 |
| `GET` | `/api/orders?from=&to=&sellerId=&paymentStatus=&unpaidOnly=&productId=` | C N | Tra đơn, mới nhất ở trên. Không ghi ngày thì lấy hôm nay. Tối đa 366 ngày, riêng `unpaidOnly=true` không giới hạn |
| `GET` | `/api/orders/{id}` | C N | Một đơn kèm các món |
| `PATCH` | `/api/orders/{id}/payment` | C N | Thu nợ; CHỦ sửa giảm được |
| `POST` | `/api/orders/{id}/cancel` | C | Huỷ đơn, hàng quay lại kho |

Gửi lên khi lưu đơn. **Không gửi người bán**, máy chủ lấy người đang đăng nhập:

```json
{
  "customerName": "Anh Tuấn",        // không bắt buộc
  "customerPhone": "0912 345 678",   // không bắt buộc
  "paymentMethod": "CASH",           // CASH hoặc TRANSFER
  "discountAmount": 20000,           // giảm trên cả đơn, mặc định 0
  "paidAmount": 200000,              // khách đã trả. 0 = nợ hết. Không gửi = trả đủ (giao diện luôn gửi)
  "note": "Giao chiều mai",
  "allowNegativeStock": false,       // true = người bán đã chọn "Vẫn bán"
  "clientRequestId": "3f2a9c1e-7b1d-4c55-9a0e-1c2d3e4f5a6b",  // mã của giỏ hàng (mục 8, số 2)
  "items": [                         // 1 tới 200 món
    { "productId": 1,  "quantity": 5, "unitPrice": 45000 },
    { "productId": 41, "quantity": 2, "unitPrice": 300000 }   // luôn gửi giá đang hiện trên màn hình
  ]
}
```

Nhận về:

```json
{
  "id": 146, "code": "HD261226-00146", "orderDate": "2026-12-26T08:33:58",
  "sellerId": 2, "sellerName": "Mẹ", "customerName": "Anh Tuấn", "customerPhone": "0912 345 678",
  "subtotal": 825000, "discountAmount": 20000, "totalAmount": 805000,
  "paymentMethod": "CASH", "paymentStatus": "PARTIAL", "paidAmount": 200000, "remainingAmount": 605000,
  "note": "Giao chiều mai", "status": "COMPLETED",
  "items": [
    { "productId": 1, "productName": "Ống nhựa PPR D20 (4m)", "unit": "cây", "quantity": 5,
      "listPrice": 45000, "unitPrice": 45000, "lineTotal": 225000 },
    { "productId": 41, "productName": "Gạch lát nền 60x60 bóng kính", "unit": "thùng", "quantity": 2,
      "listPrice": 320000, "unitPrice": 300000, "lineTotal": 600000 }
  ]
}
```

Danh sách đơn (`GET /api/orders`) là một mảng, mỗi phần tử có: `id`, `code`, `orderDate`, `sellerName`, `customerName`, `totalAmount`, `paidAmount`, `paymentMethod`, `paymentStatus`, `status`. Ba ô "số đơn, tổng tiền, còn nợ" ở đầu trang do giao diện tự cộng.

Thu nợ:

```json
{ "paidAmount": 500000, "expectedPaidAmount": 200000, "note": "Trả thêm" }
```

- `paidAmount` là **tổng** khách đã trả sau lần này, không phải số vừa thu thêm.
- `expectedPaidAmount` là số "đã trả" đang hiện trên màn hình, **bắt buộc**. Khác số trong database → 409 `CONCURRENT_UPDATE`.
- CHỦ gửi số nhỏ hơn số đã trả (sửa lúc gõ nhầm) thì `note` là lý do và bắt buộc.

### 4.8. Kho

| Cách gọi | Địa chỉ | Ai | Ghi chú |
|---|---|---|---|
| `GET` | `/api/inventory/low-stock` | C N | Các sản phẩm sắp hết và hết, ít nhất ở trên |
| `POST` | `/api/inventory/receipts` | C N | Nhập hàng → 201 |
| `GET` | `/api/inventory/receipts` | C N | 50 phiếu gần nhất |
| `POST` | `/api/inventory/adjustments` | C | Kiểm kê |
| `GET` | `/api/inventory/movements?productId=1` | C N | 100 dòng sổ kho gần nhất của một món |

Nhập hàng:

```json
{
  "supplierId": 1, "note": "Nhập đợt đầu tháng",   // đều không bắt buộc
  "updateCostPrice": true,                          // mặc định true: lấy giá lần này làm giá nhập của sản phẩm
  "clientRequestId": "8a1c9c1e-7b1d-4c55-9a0e-1c2d3e4f5a6b",
  "items": [ { "productId": 1, "quantity": 50, "costPrice": 32000 } ]
}
```
→ `{ "id": 1, "code": "PN261226-00001", "receiptDate": "…", "supplierName": "NPP Điện nước A (demo)", "totalAmount": 1600000, "itemCount": 1 }`

Kiểm kê: `{ "productId": 1, "actualQty": 129, "expectedStockQty": 131, "note": "Vỡ 2 cây" }`. `actualQty` là số **đếm được**, `expectedStockQty` là số tồn đang hiện trên màn hình.
→ `{ "id": 366, "type": "ADJUSTMENT", "quantityChange": -2, "stockAfter": 129, "refType": null, "refId": null, "note": "Vỡ 2 cây", "createdAt": "…" }`

### 4.9. Báo cáo (chỉ CHỦ)

| Cách gọi | Địa chỉ | Ghi chú |
|---|---|---|
| `GET` | `/api/reports/revenue?from=&to=&groupBy=DAY` | `groupBy`: `DAY`, `WEEK` (từ thứ Hai), `MONTH` |
| `GET` | `/api/reports/best-sellers?from=&to=&limit=10&rankBy=QUANTITY` | `limit` từ 1 tới 100 |
| `GET` | `/api/reports/slow-moving?days=30` | Không gửi `days` thì lấy theo cấu hình (30) |
| `GET` | `/api/reports/gross-profit?from=&to=&groupBy=MONTH` | |
| `GET` | `/api/reports/revenue/export?from=&to=` | File Excel mẫu S1a-HKD. Tải bằng `Api.download(url, tenFile)` |

Câu trả lời mẫu (mỗi loại lấy một dòng):

```json
// revenue
{ "from": "2026-12-01", "to": "2026-12-26", "groupBy": "WEEK",
  "rows": [ { "periodStart": "2026-11-30", "label": "Tuần 30/11 – 06/12", "orderCount": 11, "revenue": 24344000 } ],
  "totalOrders": 52, "totalRevenue": 55367000 }

// best-sellers. revenue ở đây chưa trừ giảm giá cả đơn, nên cộng lại có thể lớn hơn báo cáo doanh thu
{ "rows": [ { "rank": 1, "productId": 4, "productName": "Co PPR D20", "unit": "cái", "quantitySold": 45, "revenue": 135000, "orderCount": 7 } ] }

// slow-moving. lastSoldAt = null là chưa bán lần nào
{ "days": 30, "asOf": "2026-12-26",
  "rows": [ { "productId": 18, "code": "SP018", "name": "Bếp từ đôi âm kính", "categoryName": "Bếp từ", "unit": "cái",
              "stockQty": 5, "costPrice": 5370000, "stockValue": 26850000, "lastSoldAt": null, "daysSinceLastSale": null } ],
  "totalStockValue": 112281000 }

// gross-profit
{ "rows": [ { "periodStart": "2026-12-01", "label": "Tháng 12/2026", "revenue": 55367000, "cost": 43999000,
              "grossProfit": 11368000, "marginPercent": 20.5 } ],
  "totalRevenue": 55367000, "totalCost": 43999000, "totalGrossProfit": 11368000, "marginPercent": 20.5 }
```

Ngày không bán gì thì không có dòng.

### 4.10. Quản lý tài khoản, nhật ký lỗi (chỉ ADMIN)

| Cách gọi | Địa chỉ | Gửi lên |
|---|---|---|
| `GET` | `/api/admin/users` | |
| `POST` | `/api/admin/users` | `{"phone":"0912345678","displayName":"Nhân viên B","role":"STAFF","password":"…","pin":"…"}` → 201 |
| `PUT` | `/api/admin/users/{id}` | `{"displayName","role","active"}`, trường nào không gửi thì giữ nguyên |
| `POST` | `/api/admin/users/{id}/reset-password` | `{"newPassword"}` → 204, người đó bị thoát ở mọi máy |
| `POST` | `/api/admin/users/{id}/reset-pin` | `{"newPin"}` → 204 |
| `GET` | `/api/admin/errors?unresolvedOnly=true` | → `{"unresolvedCount":0,"items":[…]}`, tối đa 200 dòng |
| `GET` | `/api/admin/errors/{id}` | → `{"summary":{…},"stackTrace":"…"}` |
| `POST` | `/api/admin/errors/{id}/resolve` | `{"resolved":true}` |

Một tài khoản, không bao giờ có mật khẩu hay PIN trong đó:

```json
{ "id": "00000000-0000-0000-0000-000000000004", "phone": "0900000004", "displayName": "Nhân viên A",
  "role": "STAFF", "active": true, "hasPin": true, "sellerId": 4 }
```

Luật: SĐT 9–11 chữ số; mật khẩu từ 8 ký tự, không dễ đoán; CHỦ và NHÂN VIÊN bắt buộc có PIN 4–6 số; chỉ đổi qua lại giữa CHỦ và NHÂN VIÊN.

### 4.11. Thông tin cửa hàng

| Cách gọi | Địa chỉ | Ai | Nhận về |
|---|---|---|---|
| `GET` | `/api/shop` | C N | `{"name","description","address","phone","taxCode"}`, lấy từ các dòng `APP_SHOP_…` trong `.env`. Dòng nào trống thì là `null`, trang in hiện dòng chấm |

### 4.12. Nhật ký thao tác (thêm 25/12/2026)

| Cách gọi | Địa chỉ | Ai | Ghi chú |
|---|---|---|---|
| `GET` | `/api/activity?from=&to=` | C A | Không gửi ngày thì lấy 7 ngày gần nhất, tối đa 200 dòng. ADMIN chỉ nhận việc về tài khoản |
| `GET` | `/api/activity/orders/{id}` | C | Lịch sử thao tác của một đơn |

```json
{ "id": 3, "createdAt": "2026-12-26T08:33:57", "actorName": "Mẹ", "action": "STOCK_ADJUST", "actionLabel": "Kiểm kê",
  "refType": "PRODUCT", "refId": "1", "refLabel": "Ống nhựa PPR D20 (4m)",
  "detail": "Tồn 131 → 129 cây, ghi chú: Vỡ 2 cây", "ipAddress": "127.0.0.1" }
```

---

## 5. Luồng từng màn hình

### 5.1. Bán hàng (`index.html`)

```
[Ô tìm] → bấm một món → vào GIỎ (nằm trên máy, chưa gọi API)
   ↓ trong giỏ: sửa số lượng, đơn giá, giảm giá, tên và SĐT khách → tổng tự tính lại
   ├─ [Huỷ đơn]      → xoá giỏ, không gọi API
   └─ [Xác nhận đơn] → hộp THANH TOÁN: tiền mặt / chuyển khoản, số khách trả
          → POST /api/orders
          ├─ 201: dải xanh "Đã lưu đơn HD…", nút In hóa đơn, xoá giỏ, đổi mã giỏ
          ├─ 409 INSUFFICIENT_STOCK: bảng Sản phẩm / Cần / Còn
          │      → [Quay lại sửa đơn] hoặc [Vẫn bán] = gửi lại y nguyên với allowNegativeStock: true
          ├─ 409 ORDER_ALREADY_SAVED: hỏi "đây là đơn khác?" → có thì đổi mã giỏ rồi gửi lại
          └─ mất mạng: giữ nguyên giỏ và mã, báo "bấm lại không tạo thêm đơn trùng"
```

- Gõ tới đâu tìm tới đó, chờ 250 ms sau khi ngừng gõ. Mỗi món hiện tên, giá, tồn, nhãn Còn / Sắp hết / Hết.
- Tiền do giao diện tính chỉ để xem trước. Máy chủ tự tính lại, số của máy chủ mới là số đúng.
- Ô "Khách trả" điền sẵn bằng tổng đơn. Xoá trống mà bấm lưu thì báo lỗi, không tự hiểu là trả đủ.
- Trên điện thoại: thanh tổng tiền và nút Xác nhận nằm cố định ở đáy.

### 5.2. Kho (`inventory.html`)

- **Hàng sắp hết**: bấm **Nhập hàng** ở một dòng thì sang thẻ Nhập hàng, món đó có sẵn trong phiếu.
- **Nhập hàng**: chọn nhà phân phối (không bắt buộc) → tìm và thêm món → số lượng, giá nhập (điền sẵn giá hiện tại) → lưu.
- **Kiểm kê & sổ kho** (chỉ CHỦ): chọn món → gõ số đếm được → máy hiện chênh lệch trước khi lưu.

### 5.3. Đơn hàng (`orders.html`)

- Lọc theo ngày, người bán, tình trạng thanh toán, sản phẩm. Nút nhanh: Đơn hôm nay, Đơn còn nợ (5 năm gần nhất).
- Chi tiết đơn: **Thu tiền** (gõ số vừa thu, giao diện tự cộng ra tổng), **In hóa đơn**; riêng CHỦ có **Sửa số đã trả**, **Huỷ đơn** (hỏi hai lần), lịch sử thao tác.
- Đơn đã huỷ hiện mờ, chữ gạch ngang, không có nút.

### 5.4. Báo cáo (`reports.html`, chỉ CHỦ)

Năm thẻ: Doanh thu (biểu đồ, bảng, nút tải Excel), Bán chạy (đổi được cách xếp), Bán chậm (đổi được số ngày), Lợi nhuận gộp, Nhật ký.

### 5.5. Sản phẩm (`products.html`)

Ba thẻ: Sản phẩm, Nhóm hàng, Nhà phân phối. Bấm một dòng để sửa. Giá nhập bị che: bấm ô của một món thì xem riêng món đó, **Hiện hết** thì xem cả cột, tự che sau 30 giây (D26).

### 5.6. In hoá đơn (`invoice.html`)

- Mở bằng `Ui.openInvoice(orderId)`, ra thẻ mới `/invoice.html?id=…`.
- Trang này không dùng `layout.js`. Thanh công cụ (khổ giấy, cỡ chữ, địa chỉ khách gõ tạm) có lớp `no-print` nên không lên giấy.

### 5.7. Quản lý tài khoản (`admin.html`, chỉ ADMIN)

Danh sách tài khoản; tạo, sửa, khoá; đặt lại mật khẩu, PIN; nhật ký lỗi; nhật ký tài khoản.

---

## 6. Nguyên tắc giao diện

- Người dùng chính là bố mẹ lớn tuổi, quán từng bỏ Sapo vì phức tạp: **càng ít bước càng tốt**.
- Chữ từ 18px, nút cao từ 44px, màu rõ. Có chữ đi kèm biểu tượng, đừng để biểu tượng đứng một mình.
- Tiền có dấu chấm hàng nghìn, có chữ "đ", ô nhập tiền có dòng đọc bằng chữ ở dưới.
- Việc khó quay lại (huỷ đơn, ngừng kinh doanh, sửa giảm tiền) phải hỏi lại, và nói rõ chuyện gì sẽ xảy ra.
- Chú thích code bằng tiếng Việt, từng bước.

## 6A. Dùng được trên điện thoại: bắt buộc

Cả ba người đều đi giao hàng và dùng điện thoại để xem tồn, lập đơn, thu nợ.

| Thiết bị | Chiều rộng phải thử |
|---|---|
| Điện thoại nhỏ | **360 px**, mức tối thiểu |
| Điện thoại lớn | 414 px |
| Máy tính bảng | 768 px |
| Máy ở quầy | từ 1280 px |

- **Không có thanh cuộn ngang** ở 360 px. Bảng nhiều cột thì chuyển thành thẻ, mỗi dòng một thẻ.
- Nút và ô nhập cao từ 44 px, cách nhau từ 8 px.
- Ô số dùng `inputmode="numeric"` hoặc `"decimal"` để điện thoại bật bàn phím số.
- Hộp thoại mở toàn màn hình trên điện thoại.
- Đạt khi: ở 360 px làm trọn được một đơn (tìm → thêm 2 món → sửa số lượng → xác nhận → thanh toán) mà không phải phóng to, không kéo ngang, không bấm nhầm.

Cách thử: Chrome → F12 → biểu tượng điện thoại → chọn 360 px. Rồi thử lại trên điện thoại thật.

---

## 7. Ẩn, hiện theo vai trò

`layout.js` gắn lớp `role-owner`, `role-staff` hoặc `role-admin` lên thẻ `<body>`. Trong HTML:

- Thêm lớp `owner-only-action` vào nút, thẻ chỉ CHỦ được dùng.
- Thêm lớp `owner-only-col` vào cột chỉ CHỦ được xem.

Hai lớp này chỉ giấu đi cho gọn. **Chặn thật nằm ở `SecurityConfig.java`**: thêm chức năng chỉ dành cho CHỦ thì phải sửa cả hai chỗ.

Vào nhầm trang thì `layout.js` tự đưa về: ADMIN về `/admin.html`, người khác vào trang ADMIN thì về `/`, NHÂN VIÊN vào Báo cáo thì về `/`.

---

## 8. Những chỗ dễ làm sai

Mỗi mục dưới đây là một lỗi từng xảy ra. Viết lại giao diện thì giữ đủ.

1. **Ô số không được đoán.** Đừng dùng kiểu `parseInt(s.replace(/\D/g,''))`: "abc" thành 0, "1.5" thành 15. Dùng `Ui.checkMoney(raw, nhãn)`, `Ui.checkQty(raw, nhãn)`, có `error` thì hiện dưới ô và không gửi.
2. **Mã lần bấm lưu.** Bắt đầu giỏ mới thì sinh mã bằng `Ui.newRequestId()`, bấm lưu lại (mất mạng, F5) phải gửi **đúng mã cũ**. Lưu thành công rồi mới đổi mã. Mỗi lần bấm lại sinh mã mới thì coi như không có, và sẽ ra đơn trùng.
3. **Gửi kèm số đang hiện trên màn hình** khi thu nợ, kiểm kê, sửa sản phẩm. Lấy đúng con số người dùng **đang nhìn**, đừng gọi API lấy số mới ngay trước khi gửi, vì làm vậy là bỏ qua luôn bước kiểm tra.
4. **Gặp `CONCURRENT_UPDATE` thì không tự gửi lại.** Hiện số mới để người dùng tự quyết định.
5. **Luôn gửi `unitPrice`** đang hiện, kể cả khi người bán không sửa giá. Chủ có thể vừa đổi giá niêm yết.
6. **Chữ lấy từ dữ liệu phải qua `Ui.esc()`** trước khi đưa vào `innerHTML`.
7. **Không viết `onclick="…"`, không viết `<script>` trong trang.** CSP chặn, nút bấm sẽ không chạy mà không báo gì (xem thẻ Console khi F12). Gắn sự kiện bằng `addEventListener` trong file `.js`.
8. **Hai hộp thoại nối nhau:** mở hộp thứ hai khi hộp đầu đang đóng dở thì Bootstrap bỏ qua. `Ui.confirmModal` đã xử lý, nên dùng nó thay vì tự gọi `bootstrap.Modal`.
9. **Form sửa sản phẩm:** nhóm hàng, nhà phân phối hiện tại đã bị ẩn thì **vẫn phải có trong ô chọn** (kèm chữ "(ngừng hợp tác)"). Không có thì bấm Lưu là mất nhà phân phối.
10. **Đổi mật khẩu, PIN, đổi người** đều trả về vé mới. Quên `Api.setToken(...)` thì thao tác kế tiếp bị đẩy ra trang đăng nhập.
11. **Đăng xuất phải xoá giỏ nháp**, vì trong đó có tên và SĐT khách. Hết hạn đăng nhập bình thường thì giữ lại để làm tiếp.

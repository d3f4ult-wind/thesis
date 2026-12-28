# Nhật ký sửa đổi nhánh main

File này để bạn kiểm tra: **vấn đề gì, sửa ra sao, sửa ở đâu, đã thử thế nào**, và cả những chỗ **chưa làm**.
Vấn đề được đánh số (A1, B2, S3…) đúng như trong `nghiep-vu/SO_SANH_NGHIEP_VU.md`, muốn biết kỹ hơn thì mở file đó ra tra.

Muốn xem đúng từng dòng đã đổi: `git diff f8022dc`. Mình **không commit gì**, bạn xem xong tự commit.

Ký hiệu: ✅ đã sửa và đã thử · ⏳ chưa làm · 👤 việc bạn phải tự làm · ⚪ biết nhưng để nguyên, có lý do

**Giữ nguyên của bạn ấy:** cách chia thư mục, cách đặt tên (biến riêng có dấu `_`, hàm phụ ở lớp `…Extension`), giao diện, màu sắc, các chức năng làm thêm (nhiều cửa hàng, biến thể, nhập Excel, đọc ảnh bằng AI, thống kê theo giờ, MinIO, Redis). Chín file tạo bảng `V0001` tới `V0009` không đổi một dòng nào.

**Cách mình thử.** Tất cả chạy trên máy của mình, chưa chạy trên máy bạn:

| Thử gì | Kết quả |
|---|---|
| Test tự động (JUnit), chạy với PostgreSQL và Redis thật | 85 test, đạt cả 85 |
| Gọi thẳng API bằng script, kể cả đóng vai người phá | 171 mục, đạt cả 171. Chạy lại lần nữa bằng tài khoản database ít quyền cũng đạt |
| Gọi hết 69 địa chỉ của API bằng 5 loại người (chưa đăng nhập, nhân viên, chủ, quản trị viên, chủ quán khác) | 345 lần gọi, lần nào không được phép cũng bị chặn. Đã đưa vào test tự động (`ApiPermissionTest`), thêm địa chỉ mới mà quên khai báo quyền thì test báo hỏng |
| Bấm trên trình duyệt thật (Chrome, màn hình máy tính và điện thoại) | 122 bước, đạt cả 122, không có lỗi nào trong bảng điều khiển của trình duyệt |
| Chạy trọn bộ bằng Docker | Xem `CHAY_BANG_DOCKER.md`, mục 8 |
| Cố tình bỏ các dòng khoá, nới quyền trong code rồi chạy test | Test hỏng ngay, tức là test bắt được lỗi thật |
| Nạp 20.000 đơn (gần 3 năm, mỗi ngày 20 đơn), 43.700 dòng sổ kho rồi đo tốc độ | Lưu một đơn 0,04 giây, mở trang Kho, Đơn hàng 0,02 giây, thống kê cả năm 0,2 giây. Đo trên máy ảo 2 nhân, máy bạn có thể nhanh hoặc chậm hơn |

---

## 1. Sai tiền, sai kho

| # | Sửa thế nào | Sửa ở đâu | Thử bằng |
|---|---|---|---|
| A1 ✅ | Số lượng nhận 2 số lẻ. Gửi 3 số lẻ thì báo lỗi chứ không tự cắt | `V0014`, `V0015`, `SaleOrderProductRequest`, `application.properties` (`accept-float-as-int=false`), `lib/money.ts` | Bán 2,55 m² → kho trừ đúng 2,55 |
| A2 ✅ | Đơn có tiền hàng, giảm giá, tổng đơn, đã trả. Còn nợ và tình trạng do máy tự tính | `V0014`, `SaleOrderService`, `EPaymentStatus` | Trả 500.000 cho đơn 963.000 → hiện còn nợ 463.000 |
| A3 ✅ | Tiền mặt hoặc chuyển khoản | `EPaymentMethod`, `payment-dialog.tsx` | |
| A4 ✅ | Mỗi giỏ một mã ngẫu nhiên, bấm bao nhiêu lần cũng một đơn | `SaleOrderService.create` (bước 2), `lib/request-id.ts`, `lib/cart.ts` | Bấm 6 lần cùng lúc → 1 đơn |
| A5 ✅ | Giảm giá từ 0 tới đúng bằng tiền hàng. Chặn ở giao diện, máy chủ và database | `applyMoney`, `chk_sale_order_discount` | Gửi −1.000.000 → bị từ chối |
| A6 ✅ | Bỏ hẳn chức năng sửa đơn, xoá đơn | `SaleOrderController`, `SaleOrderService`, `orders-view.tsx` | Địa chỉ cũ gọi vào không còn |
| A7 ✅ | Bỏ ô ngày tạo đơn, giờ bán lấy theo máy chủ | `SaleOrderCreateRequest` | |
| A8 ✅ | Sổ kho chỉ thêm dòng. Database có khoá, sửa hay xoá dòng cũ là bị từ chối | `V0015`, `StockServiceExtension.record` | Mở database gõ `DELETE FROM stock` → bị từ chối |
| A9 ✅ | Huỷ đơn thì ghi thêm dòng cộng lại, không xoá dòng trừ | `SaleOrderService.cancel`, `revertSaleOrder` | 5 người bấm huỷ cùng lúc → kho cộng đúng một lần |
| A10 ✅ | Thiếu hàng thì hiện danh sách món thiếu, người bán chọn sửa đơn hoặc "Vẫn bán" | `checkStock`, `payment-dialog.tsx` | 8 người mua món còn 5 cái → đúng 5 người mua được |
| A11 ✅ | Kiểm kê gửi số đếm kèm số đang thấy, máy chủ khoá sản phẩm rồi mới so | `StockService.adjust`, `stock-adjust-view.tsx` | Đang đếm mà có người bán → bị từ chối, hiện số mới |

## 2. Khách yêu cầu mà bản cũ chưa có

| # | Đã thêm | Ở đâu |
|---|---|---|
| B1 ✅ | Tài khoản có tên. Đơn, phiếu, sổ kho đều hiện tên người làm | `V0010`, `account.name` |
| B2 ✅ | Đổi người bằng PIN, sai 5 lần thì khoá | `AuthService.switchAccount`, `switch-account-dialog.tsx` |
| B3 ✅ | Tên, SĐT khách trên đơn, không bắt buộc | `V0014`, `payment-dialog.tsx` |
| B4 ✅ | Sửa thẳng đơn giá từng món, vẫn lưu giá niêm yết | `product_unit_price`, `order-editor.tsx` |
| B5 ✅ | Thu nợ, lọc đơn còn nợ. Nhân viên chỉ thu thêm, chủ sửa giảm phải ghi lý do | `updatePayment`, `collect-debt-form.tsx`, `orders-view.tsx` |
| B6 ✅ | Nhà phân phối, phiếu nhập nhiều dòng có giá nhập | `V0012`, `V0015`, `StockReceiptService`, `SupplierService` |
| B7 ✅ | Nhân viên cũng lọc được món sắp hết, bấm một nút là mở phiếu nhập món đó | `stock-view.tsx` |
| B8 ✅ | Hàng bán chậm, kèm số vốn đang nằm trong kho | `getSlowProducts`, `products-tab.tsx` |
| B9 ✅ | Sổ doanh thu mẫu S1a-HKD | `RevenueBookService` |
| B10 ✅ | In hoá đơn A4, A5, giấy cuộn 80 và 58 mm, có tiền bằng chữ | `app/print/order/`, `lib/invoice.ts` |
| B11 ✅ | Che giá nhập, bấm món nào hiện món đó, tự che sau 30 giây | `use-cost-reveal.ts`, `cost-price.tsx` |
| B12 ✅ | Tìm không dấu, gõ vài chữ không liền nhau cũng ra | `V0018`, `SpecificationBuilder` |
| B13 ✅ | Nhân viên có trang Đơn hàng, Sản phẩm (chỉ xem), Kho, và in được | `getWorkingShop`, `shop-shell.tsx` |
| B14 ✅ | Bấm vào ảnh nhỏ thì mở ảnh lớn gần kín màn hình cho khách xem, ở trang Bán hàng và Sản phẩm. Ảnh chụp điện thoại tự thu nhỏ trước khi gửi (thử ảnh 6,5 MB còn 0,8 MB) | `product-photo.tsx`, `sale-product-picker.tsx`, `lib/image.ts` |

## 3. Hiểu nhầm ý khách

| # | Đã sửa |
|---|---|
| C1 ✅ | Bỏ trạng thái "Chờ xác nhận". Lưu đơn là trừ kho luôn. Đơn đang chờ của bản cũ chuyển thành đã huỷ, vì lúc đó chưa trừ kho |
| C2 ✅ | "Tồn tối thiểu" đổi thành "Ngưỡng sắp hết", chỉ nhắc, không chặn bán |
| C3 ✅ | Bỏ tồn tối đa |
| C4 ✅ | Bỏ tỷ lệ quy đổi đơn vị. Tên đơn vị của sản phẩm cũ vẫn giữ |
| C5 ✅ | Quản trị viên không vào được cửa hàng, cũng không tự thêm mình vào được |
| C6 ✅ | Chủ làm được mọi việc của nhân viên |

## 4. Bảo mật

| # | Sửa thế nào | Ở đâu |
|---|---|---|
| S1 ✅ | Bỏ tài khoản có sẵn `0987654321`. Quản trị viên đầu tiên lấy từ file cấu hình, mật khẩu yếu thì không khởi động | `V0010`, `AdminInitializer` |
| S2 ✅ | Sai 5 lần khoá 5 phút, rồi 15 phút, 1 giờ, 24 giờ. Gửi 20 lần cùng lúc cũng chỉ được thử 5 lần | `AttemptLimiter` |
| S3 ✅ | Chỉ nhận đúng địa chỉ giao diện. Cookie `SameSite=Strict` | `SecurityConfig` |
| S4 ✅ | Máy chủ không gửi giá nhập cho nhân viên, cũng không cho lọc hay sắp xếp theo giá nhập | `ProductService`, `SaleOrderService`, `StockReceiptService` |
| S5 ✅ | Bỏ chức năng xoá nhật ký, database cũng khoá | `V0016` |
| S6 ✅ | Cửa hàng đã có dữ liệu thì không xoá được | `ShopService.delete` |
| S7 ✅ | Sản phẩm chỉ ngừng kinh doanh, mở lại được | `ProductService.updateActive` |
| S8 ✅ | Mật khẩu từ 8 ký tự, chặn loại dễ đoán | `SecretRules` |
| S9 ✅ | Swagger tắt, muốn bật phải tự khai báo | `application.properties` |
| S10 ✅ | Gói dữ liệu tối đa 2 MB, gửi ảnh và Excel tối đa 16 MB | `RequestSizeFilter`, `application.properties` |

Sửa thêm, không có trong bảng so sánh:

| | Vấn đề | Sửa thế nào |
|---|---|---|
| ✅ | Ngày nào cũng mở app thì phiên đăng nhập được gia hạn mãi, nhặt được điện thoại là dùng mãi | Tối đa 30 ngày phải gõ lại mật khẩu |
| ✅ | Đổi thẻ dài ngày bằng hai lệnh rời (đọc rồi xoá), hai yêu cầu tới cùng lúc dùng được chung một thẻ | Gộp thành một lệnh, mỗi thẻ chắc chắn chỉ dùng được một lần |
| ✅ | Địa chỉ máy người dùng lấy từ header `X-Forwarded-For`, mà header này ai gửi cũng bịa được | Không đọc header đó nữa, vì giờ địa chỉ máy dùng để đếm số lần gõ sai |
| ✅ | Lỗi bất ngờ chỉ nằm trong log của máy chủ, người dùng báo "app bị lỗi" thì khó tìm ra lỗi nào | Màn hình hiện mã `E-7K2M9P`, quản trị viên tra mã đó ở trang Lỗi hệ thống |
| ✅ | Trang web không có lớp chặn mã lạ | Thêm CSP (mỗi lần tải trang một mã ngẫu nhiên), chặn nhúng vào khung |
| ✅ | App vào database bằng tài khoản chủ | Bản Docker có tài khoản riêng `thesis_app`, không sửa được bảng, không tắt được khoá sổ kho |
| ✅ | Ảnh sản phẩm đi thẳng từ kho ra trình duyệt, mất header bảo vệ | Đi qua `app/files/[...path]/route.ts`. Phát hiện lúc chạy thử bằng Docker |
| ✅ | Thêm người vào cửa hàng, nhật ký ghi chung chung là "Tạo mới", "Xóa" | Ghi rõ "Thêm người vào cửa hàng", "Đổi vai trò", "Bỏ người khỏi cửa hàng" |

Có những chỗ bạn ấy đã làm tốt từ đầu, mình chỉ giữ lại: mật khẩu băm bằng BCrypt, vé đăng nhập kiểm thêm ở Redis nên khoá tài khoản là mất quyền ngay, cookie JavaScript không đọc được, nhận loại ảnh bằng mấy byte đầu của file, tên ảnh ngẫu nhiên.

Giải thích từng lớp bảo mật và các câu thầy cô hay hỏi: `BAO_MAT.md`.

## 5. Lỗi gặp trong lúc sửa giao diện

| | Vấn đề | Sửa thế nào |
|---|---|---|
| ✅ | Bấm Đăng nhập trước khi trang tải xong thì thỉnh thoảng bị văng ra | Khoá nút tới khi trang sẵn sàng, và bắt các yêu cầu xếp hàng |
| ✅ | Màn hình 1366 px: bảng giỏ hàng, bảng sản phẩm phải kéo ngang | Thu gọn cột |
| ✅ | Điện thoại: nút Thanh toán bị trôi xuống dưới khi giỏ dài | Thanh dính ở đáy màn hình |
| ✅ | Mở trang bằng địa chỉ trong mạng nhà (`http://192.168…`) thì trình duyệt tắt vài chức năng, app không sinh được mã giỏ | Có cách sinh mã thứ hai |
| ✅ | Phông chữ tải từ Google mỗi lần build, mạng chặn Google Fonts là build hỏng | Để sẵn phông Be Vietnam Pro trong dự án |
| ✅ | Một ví dụ trong chú thích của `lib/money.ts` ghi sai số | Đã chạy thử và thay bằng ví dụ đúng |

### Rà lại lần nữa, ngày 28/12

Lúc viết bộ học phản biện, mình so từng câu với code đang chạy nên lộ thêm mấy chỗ nhỏ:

| | Vấn đề | Sửa thế nào |
|---|---|---|
| ✅ | File Excel 9 trang ghi "Lợi nhuận", "Giá nhập", còn màn hình ghi "Lãi gộp", "Giá vốn". Chủ quán dễ tưởng là lãi thật | Đổi chữ trong file Excel cho giống màn hình (`StatisticExcelService`) |
| ✅ | Hình 4.6 trong báo cáo ghi máy chủ trả mã 201, code trả 200 | Sửa hình và file nguồn `diagram/sequence/03-luu-don-ban-hang.mmd` |
| ✅ | Mã PlantUML và Mermaid của hình use case Kho thiếu tên một ô, dán vào là hiện chữ "TON" | Sửa `diagram/scripts/gen_usecase.py` rồi xuất lại. Hình trong báo cáo thì vẫn đúng từ trước |
| ✅ | Báo cáo không giải thích khung nền xám trong biểu đồ trình tự | Thêm một câu ở mục 4.2: đó là phạm vi của một giao dịch |
| ✅ | Hình 4.3 có mấy chữ `0..1` bị đường kẻ đè lên, in ra khó đọc | Xếp lại hình bằng tay, file nguồn mới là `diagram/report/class-01-ban-hang-kho.drawio`. Thêm một câu ở mục 4.1.3 nói rõ hình lược bớt vài mũi tên |
| ✅ | Bài học về Spring Boot ghi sai thứ tự khởi động | Sửa theo log chạy thật: Flyway, so bảng, tạo lớp, mở cổng 3000, rồi mới tạo quản trị viên |

Thêm mới: bộ dữ liệu mẫu ở `du-lieu-mau/`, bấm đúp một file là có 6 tháng bán hàng để thử. Cách dùng ở `CHAY_BANG_DOCKER.md`, mục 9.

## 6. Ba điều bạn ấy nhắn

✅ Build một lệnh, chạy ở cổng 3001 · ✅ mở cổng 3000 và 3001 · 👤 khoá Gemini. Giải thích ở `CHAY_BANG_DOCKER.md`, mục 2.

Một điều mình **không** làm theo đúng từng chữ: bạn ấy bảo cho `.env.production` vào image. File của frontend thì đã cho vào. File của backend có mật khẩu nên không cho vào, Docker nạp lúc chạy.

## 7. Việc bạn phải tự làm

**Bốn việc nên làm trước, vì liên quan tới chuyện bảo vệ:**

| | Việc | Vì sao |
|---|---|---|
| 👤 | **Hỏi thầy: phiếu giao nhiệm vụ ghi MySQL, bản này dùng PostgreSQL, có được không** | Đây là chỗ lệch với phiếu mà mình không tự quyết được. Thầy đồng ý thì xin thầy ghi lại vài chữ, qua tin nhắn cũng được. Thầy không đồng ý thì nộp bản ở nhánh `backup`, bản đó dùng MySQL |
| 👤 | **Nói trước với thầy là phần khung do đồng nghiệp dựng**, bạn làm phần nghiệp vụ, kiểm thử, tài liệu | Báo cáo đã viết đúng như vậy ở lời cảm ơn, mục 1.2 và mục 5.6. Để thầy tự phát hiện ra lúc hỏi thì khó giải thích hơn nhiều |
| 👤 | Hỏi khoa có bắt khai báo việc dùng công cụ AI không | Mỗi trường một quy định. Có thì ghi thêm vào lời cảm ơn |
| 👤 | Đọc báo cáo một lượt, điền các chỗ còn trống | Danh sách ở `report_latex/HUONG_DAN_HINH.md`: ảnh chụp trên máy bạn, kết quả bấm tay, chữ ký, tên người được cảm ơn |

**Các việc còn lại:**

| | Việc | Vì sao mình không làm được |
|---|---|---|
| 👤 | Vào https://aistudio.google.com/apikey **xoá khoá Gemini cũ**, tạo khoá mới, dán vào dòng `GEMINI_API_KEY=` trong `backend\.env.production` | Khoá cũ đã gửi qua chat, coi như lộ. Khoá mới chỉ nên có bạn biết |
| 👤 | Chạy `docker compose up -d --build` lần đầu, xem năm phần có khoẻ không | Mình không điều khiển được Docker trên máy bạn |
| 👤 | Đăng nhập quản trị, đổi mật khẩu, tạo tài khoản và cửa hàng | |
| 👤 | Chạy test một lần trên máy bạn. Mở terminal ở `E:\thesis\backend`, gõ `docker compose --env-file .env.development up -d postgres redis`, đợi vài giây rồi gõ `.\mvnw.cmd test`. Đúng là thấy `Tests run: 85, Failures: 0, Errors: 0` | Mình chạy trên máy khác. Thầy bảo "chạy cho xem" thì bạn phải chạy được. Test dùng database riêng tên `thesis_test`, không đụng dữ liệu đang có |
| 👤 | In thử một hoá đơn bằng máy in thật | Mình chỉ in ra PDF để xem |
| 👤 | Cho bố mẹ dùng thử, hỏi chữ có nhỏ quá không | Bản này dùng chữ cỡ 14, nhỏ hơn bản ở nhánh `backup`. Thấy nhỏ thì giữ Ctrl rồi bấm dấu + để phóng to trang, trình duyệt sẽ nhớ |
| 👤 | Thử chức năng đọc ảnh bằng AI khi đã có khoá | Mình không có khoá nên chỉ thử được phần từ chối khi chưa có khoá |
| 👤 | Xem lại thay đổi rồi commit | Bạn quyết định chia commit thế nào |

## 8. Chưa làm, hoặc để nguyên

| | Việc | Lý do |
|---|---|---|
| ⏳ | Chưa thử trên Windows, chưa kéo image thật từ Docker Hub | Máy của mình bị chặn Docker Hub, phải dùng image tự dựng cùng tên |
| ⏳ | Chưa thử với dữ liệu thật của bản cũ | Mình tự tạo dữ liệu kiểu cũ để thử chín file chuyển đổi, tổng tiền và tồn trước sau bằng nhau. Nếu bạn ấy có database đang dùng thật thì **sao lưu trước** khi chạy bản mới |
| ⏳ | Chưa có test tự động cho giao diện nằm trong dự án | Các kịch bản bấm thử là của mình, chạy bên ngoài. Thêm vào dự án thì phải cài thêm thư viện |
| ⚪ | Bản đầu có "giảm giá từng dòng", nay không còn | Khách mặc cả thẳng đơn giá. Tiền giảm của đơn cũ được cộng dồn lên giảm giá cả đơn, tổng không đổi |
| ⚪ | Tồn kho cộng từ sổ mỗi lần xem, không có cột riêng | Cách của bạn ấy, đơn giản và không bao giờ lệch. Quán nhỏ thì đủ nhanh |
| ⚪ | Trả lại từng món, danh sách khách hàng, giá nhập bình quân, hoá đơn điện tử | Khách chưa yêu cầu, xem mục 7 của `nghiep-vu/NGHIEP_VU.md` |

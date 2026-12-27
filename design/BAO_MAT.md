# Bảo mật của app: trả lời câu hỏi của GVHD

> Câu hỏi ở buổi demo 19/12/2026: *"Security của database và backend đã thực sự chắc chắn chưa, mã hoá thế nào, phương thức gì?"*
>
> **Cập nhật 26/12/2026**, khớp code sau đợt sửa bảo mật (`NHAT_KY_SUA_LOI.md` phần 2). Bản trước của file này có danh sách 15 hạn chế, phần lớn đã sửa xong,
> xem mục 4.
>
> Câu nào ghi "đã có" đều chỉ ra được trong code hoặc cấu hình. Cái nào chưa làm thì ghi rõ là chưa làm. Cách cài đặt an toàn khi chạy thật: thư mục `deploy/`.
>
> Đừng lẫn với `E:\DoAnTotNghiepWeb\docs\BAO_MAT.md`: file đó tả bản cũ, đăng nhập kiểu khác.

Trong file: [0. Trả lời trong 1–2 phút](#0-trả-lời-trong-12-phút) · [1. Băm, mã hoá, ký](#1-băm-mã-hoá-ký-ba-việc-khác-nhau) ·
[2. Từng thứ được bảo vệ thế nào](#2-từng-thứ-được-bảo-vệ-thế-nào) · [3. Đối chiếu OWASP](#3-đối-chiếu-owasp-top-102025) ·
[4. Đã sửa gì, còn gì](#4-đã-sửa-gì-còn-gì) · [5. Câu hỏi phản biện](#5-câu-hỏi-phản-biện-hay-gặp) · [6. Nguồn](#6-nguồn)

## 0. Trả lời trong 1–2 phút

> Thưa thầy, em không dám nói là chắc chắn tuyệt đối. Em bảo vệ theo nhiều lớp, và đối chiếu với danh sách 10 nhóm lỗ hổng phổ biến của OWASP bản 2025:
>
> 1. **Mật khẩu và PIN không lưu trong database.** Database chỉ có chuỗi băm bcrypt, cost 12. Từ chuỗi đó không tính ngược ra mật khẩu được, kể cả
>    em là người quản trị cũng không đọc được.
> 2. **Đăng nhập bằng JWT.** Đăng nhập đúng thì máy chủ phát một vé sống 15 phút, ký bằng HMAC-SHA, khoá bí mật nằm trong biến môi trường chứ không nằm
>    trong mã nguồn. Kèm theo là một mã dài ngày nằm trong cookie mà JavaScript không đọc được, chỉ dùng để đổi vé mới.
> 3. **Quyền được kiểm tra ở máy chủ, đọc lại từ database ở mỗi lần gọi.** Khoá tài khoản hay đổi mật khẩu là máy đang đăng nhập bị thoát ngay.
> 4. **Chống dò.** Sai 5 lần là khoá, khoá lâu dần tới 24 giờ. PIN đếm theo người bị dò nên đổi máy, đổi cookie không ăn thua.
> 5. **Database tự giữ luật về tiền.** Có người mở database sửa thẳng "đã trả nhiều hơn tổng đơn" thì MySQL cũng từ chối.
> 6. **Biết ai đã làm gì.** Sửa giảm tiền, huỷ đơn, đổi giá, kiểm kê đều ghi tên người làm vào nhật ký, không có nút xoá.
> 7. **Khi cài cho quán:** đường truyền HTTPS, cổng MySQL không mở ra ngoài, app dùng tài khoản MySQL riêng ít quyền, bản sao lưu được mã hoá.
>
> Em có viết một chương trình đóng vai người dùng xấu, thử 15 việc app phải chặn (`tools/ThuBaoMat.java`), thầy muốn xem em chạy luôn.
>
> Chỗ còn hạn chế: chưa có xác thực hai lớp; tên và SĐT khách trong database chưa mã hoá riêng; người giữ mật khẩu database thì vẫn đọc được số liệu;
> và Spring Boot 4.0 hết hỗ trợ miễn phí cuối năm 2026 nên cần nâng lên trước khi quán dùng lâu dài.

## 1. Băm, mã hoá, ký: ba việc khác nhau

Hội đồng hay hỏi chỗ này vì nhiều người gọi chung là "mã hoá".

| Việc | Ví dụ cho dễ nhớ | Có lấy lại được bản gốc không | App dùng ở đâu |
|---|---|---|---|
| **Băm** | Xay thịt: từ miếng thịt ra thịt xay, không từ thịt xay ghép lại miếng thịt được. Cùng một miếng thì xay ra giống nhau, nên so được | Không | Mật khẩu, PIN (bcrypt, cost 12) |
| **Mã hoá** | Bỏ thư vào két khoá lại: ai có chìa thì mở ra đọc được | Có, nếu có chìa | HTTPS, đường nối app với MySQL, ổ đĩa, bản sao lưu |
| **Ký** | Đóng dấu lên giấy: ai cũng đọc được tờ giấy, nhưng sửa một chữ là lộ vì không có con dấu để đóng lại | Không giấu gì nên không cần | Vé vào cửa (JWT, HMAC-SHA) |

**Vì sao mật khẩu phải băm mà không mã hoá?** Mã hoá thì phải cất chìa ở đâu đó. Lộ chìa là lộ mật khẩu của tất cả mọi người. Máy chủ chỉ cần biết mật khẩu
vừa gõ **đúng hay sai**, không cần biết nó là gì, nên băm là đủ.

**Vì sao bcrypt mà không phải SHA-256?** SHA-256 chạy quá nhanh, card đồ hoạ thử được hàng tỷ mật khẩu mỗi giây. Bcrypt cố ý chạy chậm: ở cost 12, mỗi lần
so mất khoảng 0,25 giây. Người đăng nhập không thấy gì, còn kẻ dò thì mỗi giây chỉ thử được vài cái. OWASP khuyên Argon2id cho hệ thống mới, và vẫn chấp nhận
bcrypt với cost từ 10 trở lên.

**Muối (salt) là gì?** Trước khi băm, máy trộn thêm một đoạn ngẫu nhiên vào mật khẩu. Mẹ và Bố lỡ đặt cùng một mật khẩu thì hai chuỗi trong database vẫn khác
nhau, nên nhìn vào không biết là trùng. Đoạn ngẫu nhiên đó nằm ngay trong chuỗi băm (22 ký tự sau `$2a$12$`), không cần giữ bí mật.

**JWT có mã hoá không?** Không, chỉ ký. Ai cầm vé cũng đọc được nội dung. Vì vậy trong vé chỉ có id tài khoản, số phiên bản và giờ hết hạn, **không có** tên, SĐT, vai trò.

## 2. Từng thứ được bảo vệ thế nào

### 2.1. Đăng nhập

| Thứ gì | Bảo vệ thế nào | Xem ở đâu |
|---|---|---|
| Mật khẩu | bcrypt cost 12. Ít nhất 8 ký tự, từ chối loại dễ đoán (`12345678`, `matkhau123`, dãy lặp, chứa SĐT của mình), không quá 72 byte vì bcrypt chỉ dùng 72 byte đầu | `shared/encrypt/Encrypt`, `SecretRules`; cột `account.pw_hashed` |
| PIN đổi người | bcrypt như trên, 4–6 số, không nhận `1111`, `1234`. Chỉ dùng được trên máy đã đăng nhập sẵn | `AuthService.switchAccount`; cột `account.pin_hashed` |
| Dò mật khẩu | Sai 5 lần thì khoá cặp SĐT + máy đó: 5 phút, rồi 15 phút, 1 giờ, 24 giờ. Thêm hai mức chung: một máy sai 30 lần trong một giờ, một SĐT bị sai 50 lần trong một giờ | `AttemptLimiter`, `app.login.*` |
| Dò PIN | Sai 5 lần thì khoá PIN của **người bị dò**, dò từ máy nào cũng cộng chung. Lượt thử được trừ trước khi so, nên gửi 40 yêu cầu cùng lúc cũng chỉ có 5 lần được so | `AttemptLimiter`, `app.pin.*` |
| Dò xem SĐT nào có tài khoản | Sai SĐT và sai mật khẩu báo cùng một câu, và tốn thời gian như nhau (không có tài khoản thì máy vẫn so với một chuỗi băm giả) | `AuthService` (`DUMMY_HASH`) |
| Vé vào cửa (access token) | JWT ký HMAC-SHA. Khoá 64 ký tự thì thư viện tự chọn HS512, khoá ngắn hơn 32 ký tự thì thư viện từ chối ký. Sống **15 phút** | `JWTService` |
| Mã dài ngày (refresh token) | Chuỗi ngẫu nhiên, máy chủ giữ một bản. Nằm trong cookie `HttpOnly` (JavaScript không đọc được), `SameSite=Strict` (trang khác không lợi dụng được), `Secure` khi chạy HTTPS, chỉ gửi tới `/api/auth`. Mỗi lần dùng được thêm 7 ngày, tối đa **30 ngày** | `AuthService` |
| Đổi mật khẩu, đổi PIN, khoá tài khoản | Cột `session_version` tăng 1. Vé và mã cũ mang số cũ nên bị từ chối ngay ở lần gọi kế tiếp | `Account.revokeSessions`, `JwtAuthFilter` |

### 2.2. Backend

| Thứ gì | Bảo vệ thế nào | Xem ở đâu |
|---|---|---|
| Phân quyền | Đặt một chỗ, theo địa chỉ và cách gọi. Không khớp luật nào thì phải đăng nhập mới vào được. Vai trò lấy từ database, không lấy từ vé | `config/SecurityConfig`, `middleware/JwtAuthFilter` |
| Câu lệnh SQL cài vào ô tìm (SQL injection) | 12 câu truy vấn tự viết đều cố định sẵn, chữ người dùng gõ đi vào qua tham số (`:q`), MySQL chỉ coi là chữ để tìm. Không có chỗ nào ghép chuỗi thành câu SQL | `repository/…` |
| Dữ liệu gửi lên sai | Kiểm tra kiểu, độ dài, giới hạn ở máy chủ, không tin giao diện. Gói quá 1 MB bị trả lại trước khi đọc | `dto/…`, `shared/constant/Limits`, `RequestSizeFilter` |
| Hai người sửa cùng lúc | Khoá dòng; so số cũ trên màn hình; mã lần bấm lưu | `GIAI_THICH_NGHIEP_VU.md` mục 5.3–5.7 |
| Ảnh tải lên | Xem mấy byte đầu của file chứ không tin tên file; chỉ nhận JPG, PNG, WEBP; không nhận SVG vì SVG chứa được mã chạy; tối đa 1 MB; phải đăng nhập mới xem được | `ProductImageService` |
| Câu báo lỗi | Lỗi bất ngờ chỉ hiện mã `E-XXXXXX`. Chi tiết nằm trong nhật ký lỗi, chỉ ADMIN xem | `GlobalExceptionHandler` |
| Truy vết | Bảng `activity_log`: ai, lúc nào, từ máy nào, đổi từ bao nhiêu thành bao nhiêu. Không có API sửa hay xoá, không ghi mật khẩu hay PIN | `ActivityLogService` |
| Cấu hình sai khi chạy thật | `APP_ENV=production` mà khoá JWT còn là chữ mẫu, nối MySQL bằng `root`, mật khẩu MySQL còn là chữ mẫu, hoặc đang bật chế độ demo thì app **từ chối khởi động** | `StartupSafetyCheck` |
| Trang tài liệu API (Swagger) | Tắt sẵn. Muốn dùng lúc lập trình thì bật bằng `SWAGGER_ENABLED=true` | `application.properties` |

### 2.3. Database

| Thứ gì | Bảo vệ thế nào | Xem ở đâu |
|---|---|---|
| Luật về tiền và kho | Ràng buộc CHECK: tổng = tiền hàng − giảm giá; đã trả ≤ tổng; tình trạng thanh toán khớp với số đã trả; thành tiền = giá × số lượng; số lượng > 0. Sửa thẳng bằng câu UPDATE sai thì MySQL từ chối | `V0002`, `V0008` |
| Trùng đơn, trùng phiếu nhập | Cột mã lần bấm lưu không cho trùng (UNIQUE) | `V0006` |
| Tài khoản app dùng để nối MySQL | Khi chạy thật: `qlbh_app`, chỉ có quyền trên database của app. Sao lưu dùng tài khoản khác, chỉ đọc | `deploy/windows/tao-user-mysql.sql`, `deploy/cloud/docker-compose.yml` |
| Cổng MySQL | Không mở ra ngoài. Máy quán: chỉ nghe `127.0.0.1`. Cloud: nằm trong mạng riêng của Docker | `deploy/` |
| Đường nối app với MySQL | Mã hoá TLS (mặc định của trình kết nối). Chưa kiểm tra chứng chỉ, chấp nhận được vì hai bên nằm cùng một máy | `spring.datasource.url` |
| Ổ đĩa | Cloud: Oracle mã hoá sẵn AES-256. Máy quán: phải **tự bật** BitLocker | `deploy/HUONG_DAN_WINDOWS.md` |
| Bản sao lưu | Mã hoá bằng `age` (X25519 + ChaCha20-Poly1305). Trên máy chủ chỉ có khoá để khoá lại, chìa để mở cất ở chỗ khác | `deploy/cloud/sao-luu.sh`, `deploy/windows/sao-luu.ps1` |
| Khoá JWT, mật khẩu MySQL | Trong file `.env`, không đưa lên Git | `.gitignore`, `backend/.env.example` |

### 2.4. Giao diện

| Thứ gì | Bảo vệ thế nào | Xem ở đâu |
|---|---|---|
| Mã độc cài vào tên khách, ghi chú (XSS) | Lớp 1: mọi chữ lấy từ dữ liệu đều đi qua `Ui.esc()`, `<script>` hiện ra thành chữ chứ không chạy. Lớp 2: header CSP dặn trình duyệt chỉ chạy file `.js` của chính app, nên có chỗ nào quên `esc` thì mã cài vào cũng không chạy | `js/ui.js`, `SecurityConfig` |
| Thư viện (Bootstrap, biểu đồ, phông chữ) | Đặt sẵn trong dự án, có bảng mã SHA-256 để đối chiếu. Không tải từ trang ngoài, nên trang ngoài bị sửa cũng không ảnh hưởng | `frontend/assets/vendor/` |
| Trang khác nhúng app vào khung để lừa bấm | Header `frame-ancestors 'none'`, `X-Frame-Options: DENY` | `SecurityConfig` |
| Yêu cầu giả từ trang khác (CSRF) | Vé nằm ở header do code tự gắn, trình duyệt không tự gửi. Cookie duy nhất thì đặt `SameSite=Strict` | `api.js`, `AuthService` |
| Giỏ hàng nháp có tên, SĐT khách | Xoá khi đăng xuất hoặc khi tài khoản bị khoá | `js/api.js` |
| Khách nhìn thấy giá nhập | Che bằng `••••••`, bấm xem từng món, tự che sau 30 giây. Đây chỉ là che mắt, không phải phân quyền | `js/products.js` |

### 2.5. Đường truyền khi chạy thật

- **Cách 1, máy ở quán:** điện thoại → HTTPS → Cloudflare → đường hầm mã hoá → máy quán. Có thêm một lớp Cloudflare Access: chỉ email trong danh sách mới vào được,
  phải nhập mã gửi về email. Đổi lại, Cloudflare nhìn thấy dữ liệu đi qua. Ngay trên máy quán thì mở `http://localhost`, không ra mạng.
- **Cách 2, thuê máy chủ:** điện thoại → HTTPS (TLS 1.2/1.3, chứng chỉ Let's Encrypt) → Caddy → app. Có header HSTS buộc trình duyệt luôn dùng HTTPS.

## 3. Đối chiếu OWASP Top 10:2025

| Nhóm | App làm gì | Còn thiếu |
|---|---|---|
| **A01** Phân quyền hỏng | Kiểm tra ở máy chủ, mặc định chặn, đọc lại vai trò mỗi lần gọi. Đã thử 45 API × 4 loại người = 180 trường hợp | – |
| **A02** Cấu hình sai | Không có tài khoản, mật khẩu, khoá mặc định; cấu hình mẫu thì app từ chối chạy thật; Swagger và in SQL tắt sẵn; có CSP, HSTS, Referrer-Policy | – |
| **A03** Thư viện ngoài | Phiên bản do Spring Boot quản lý; thư viện giao diện đặt sẵn trong dự án | Spring Boot 4.0 hết hỗ trợ miễn phí 31/12/2026 (4.2, số 1) |
| **A04** Mã hoá yếu | bcrypt 12, HS512, TLS, ổ đĩa và bản sao lưu mã hoá | Tên, SĐT khách chưa mã hoá riêng từng cột (4.2, số 4) |
| **A05** Cài lệnh | Truy vấn dùng tham số; `Ui.esc()` và CSP | – |
| **A06** Thiết kế thiếu an toàn | 20 luật chung luôn phải đúng (`NGHIEP_VU.md` mục 5), transaction, khoá dòng, ràng buộc trong database | – |
| **A07** Đăng nhập yếu | Giới hạn số lần sai, chặn mật khẩu dễ đoán, thu hồi được phiên, tối đa 30 ngày | Chưa có xác thực hai lớp (4.2, số 2) |
| **A08** Dữ liệu, mã bị sửa lén | Chữ ký JWT; Flyway so lại dấu vết các file đổi database; bản sao lưu bị sửa một chút là không mở được | – |
| **A09** Không có nhật ký, không cảnh báo | Nhật ký thao tác, nhật ký lỗi, ghi lại lần bị khoá vì dò | Chưa tự gửi cảnh báo qua email hay tin nhắn (4.2, số 6) |
| **A10** Xử lý lỗi sai | Một chỗ bắt mọi lỗi, hỏng giữa chừng thì quay về như cũ, không lộ chi tiết | – |

## 4. Đã sửa gì, còn gì

### 4.1. Các hạn chế ghi ở bản trước, nay đã xử lý (25/12/2026)

| Hạn chế cũ | Đã làm |
|---|---|
| Đăng nhập sai bao nhiêu lần cũng được | Giới hạn theo SĐT + máy, theo máy, theo SĐT |
| Mật khẩu tối thiểu 6 ký tự | 8 ký tự, chặn loại dễ đoán |
| Mật khẩu dài quá 72 byte gây lỗi 500 | Báo rõ là quá dài |
| Thư viện tải từ trang ngoài, không kiểm tra | Đặt sẵn trong dự án |
| Chưa có CSP | Đã có, bỏ hết `onclick="…"` viết trong trang |
| Đổi mật khẩu xong máy khác vẫn dùng tiếp | Số phiên bản tăng, máy khác bị thoát ngay |
| Thời gian trả lời làm lộ SĐT có tài khoản | So với chuỗi băm giả cho tốn thời gian như nhau |
| Khoá PIN đếm theo cookie | Đếm theo người bị dò |
| Giỏ nháp còn lại sau khi đăng xuất | Xoá khi đăng xuất |
| Vé chứa SĐT, vai trò | Chỉ còn id và số phiên bản |
| Địa chỉ máy trong nhật ký lấy từ header người gửi tự viết được | Lấy địa chỉ kết nối thật |
| Swagger, in câu SQL bật sẵn | Tắt sẵn |
| Trang đăng nhập hiện tài khoản demo cả khi chạy thật | Chỉ hiện ở chế độ demo |
| Không biết ai sửa tiền | Có nhật ký thao tác |
| (mới tìm ra) Gửi gói 90 MB vào trang đăng nhập làm app hết bộ nhớ | Từ chối gói quá 1 MB trước khi đọc |

### 4.2. Còn lại, xếp theo mức nên làm trước

1. **Spring Boot 4.0.10 hết hỗ trợ miễn phí ngày 31/12/2026.** Sau ngày đó có lỗ hổng mới thì nhánh 4.0 không được vá nữa. Để nguyên tới khi bảo vệ xong, vì đổi phiên bản sát ngày
   dễ sinh lỗi. Trước khi quán dùng thật thì nâng lên nhánh 4.1 hoặc 4.2, chạy lại 117 test và hai chương trình trong `tools/`.
2. **Chưa có xác thực hai lớp** (mật khẩu + mã trên điện thoại). Quán có bố mẹ lớn tuổi, thêm một bước là thêm khó. Đã bù bằng giới hạn số lần sai, và Cách 1 có Cloudflare Access chặn phía trước.
   Nếu làm thì nên làm cho ADMIN trước.
3. **Người giữ mật khẩu database đọc được số liệu.** Phân quyền trong app không chặn được người mở thẳng database. Quản trị viên là người phải tin được.
4. **Tên, SĐT khách trong database không mã hoá riêng.** Mã hoá từng cột thì không tìm theo tên hay SĐT được nữa. Dựa vào việc không mở cổng MySQL, mã hoá ổ đĩa và bản sao lưu.
5. **Mã dài ngày không đổi sau mỗi lần dùng, và nằm trong bộ nhớ máy chủ.** Đổi liên tục thì mạng chập chờn là bị văng ra. Khởi động lại app là mọi người phải đăng nhập lại.
6. **Chưa tự báo khi có người dò.** Có ghi vào nhật ký, chủ quán phải tự mở xem.
7. **Nhân viên biết giá nhập**, vì họ lập phiếu nhập và phải gõ giá đó. Trang Sản phẩm chỉ ẩn cột đi. Cái giấu được hẳn là doanh thu và lợi nhuận.

## 5. Câu hỏi phản biện hay gặp

**5.1. "Có người lấy được nguyên file database thì sao?"** Mật khẩu và PIN thì không đọc ra được, chỉ có thể thử từng cái, mỗi lần mất khoảng 0,25 giây. PIN chỉ có 4 số nên thử hết được,
nhưng PIN không đăng nhập được, phải có máy đã đăng nhập sẵn. Tên, SĐT khách và số liệu bán hàng thì đọc được, vì vậy em lo chặn từ ngoài: không mở cổng MySQL, app dùng tài khoản ít quyền,
mã hoá ổ đĩa và bản sao lưu.

**5.2. "JWT có mã hoá không? Khác session chỗ nào?"** Em chỉ ký, không mã hoá. Session thì máy chủ phải nhớ "mã này là của ai". JWT thì trên vé đã ghi sẵn id nên không cần nhớ. Nhưng em vẫn đọc lại
tài khoản từ database ở mỗi lần gọi, tốn thêm một câu truy vấn nhỏ, đổi lại khoá tài khoản là có hiệu lực ngay.

**5.3. "JWT đã phát ra thì không thu hồi được, vậy đăng xuất, khoá tài khoản kiểu gì?"** Mỗi tài khoản có một số phiên bản, ghi cả trong vé. Đổi mật khẩu hay bị khoá thì số trong database tăng lên, vé cũ mang số cũ
nên bị từ chối. Đăng xuất thì máy chủ xoá mã dài ngày, vé đang cầm sống nốt tối đa 15 phút và cũng đã bị xoá khỏi trình duyệt.

**5.4. "Vé để trong sessionStorage, trang bị cài mã độc thì sao?"** Đúng là mã độc chạy được trong trang thì đọc được vé. Em chặn để nó không chạy được: mọi chữ đều qua `esc()`, có CSP chỉ cho chạy file của app, thư viện đặt sẵn
trong dự án. Lỡ lộ thì vé cũng chỉ sống 15 phút, còn mã dài ngày nằm trong cookie HttpOnly, JavaScript không đọc được.

**5.5. "Sao lại tắt CSRF?"** Kiểu tấn công này dựa vào việc trình duyệt **tự động gửi cookie** khi trang lạ bấm hộ. App của em nhận ra người dùng bằng vé ở header, code phải tự gắn vào, trình duyệt không tự gửi. Cookie duy nhất
thì đặt `SameSite=Strict`, trang khác gọi tới là trình duyệt không kèm cookie. (Quyết định R12 trong `REFACTOR.md`.)

**5.6. "HTTPS mã hoá thế nào?"** Lúc bắt đầu, máy chủ đưa chứng chỉ có chữ ký của một tổ chức mà trình duyệt tin (Let's Encrypt, Cloudflare), trình duyệt xem có đúng tên miền không. Rồi hai bên thoả thuận một khoá dùng riêng cho lần kết nối
đó (ECDHE), từ đó mọi thứ gửi đi đều được mã hoá bằng khoá này (AES-GCM hoặc ChaCha20-Poly1305).

**5.7. "Em chống SQL injection, XSS thế nào?"** SQL: gõ `' OR '1'='1` vào ô tìm thì app đi tìm sản phẩm có đúng dòng chữ đó, và ra 0 kết quả. Vì chữ người dùng gõ đi vào qua tham số chứ không ghép vào câu lệnh. XSS: đặt tên khách là
`<script>…</script>` thì trang hiện nguyên dòng chữ đó. Em đã thử cả hai trên app thật.

**5.8. "Ẩn nút trên giao diện là phân quyền rồi à?"** Không ạ, chỉ để màn hình gọn. Nhân viên gọi thẳng API báo cáo vẫn bị trả 403. Mục 1 của `ThuBaoMat` thử đúng chuyện này với cả 45 API.

**5.9. "Nhân viên nghỉ việc, hoặc mất điện thoại đang đăng nhập?"** Nghỉ việc: ADMIN khoá tài khoản, thao tác kế tiếp trên điện thoại đó bị đẩy ra ngay. Mất máy: đặt lại mật khẩu, mọi máy đang đăng nhập tài khoản đó đều bị thoát. Cài theo Cách 1 thì bỏ thêm
email người đó khỏi Cloudflare Access.

**5.10. "PIN 4 số thì dò mấy phút là ra?"** Mỗi người bị dò chỉ được sai 5 lần rồi khoá, càng sai càng khoá lâu, tính ra mỗi ngày thử được khoảng 20 số trong 10.000 số. Mà muốn thử PIN thì phải có máy đã đăng nhập bằng mật khẩu.

**5.11. "Em kiểm tra bảo mật bằng cách nào?"** Hai cách. Test tự động cho từng luật (khoá sau 5 lần, đổi mật khẩu thì vé cũ hỏng…). Và một chương trình đóng vai người dùng xấu chạy vào app thật: gọi 45 API bằng 4 loại người, dò PIN bằng ba mẹo,
làm bốn kiểu vé giả, gửi file giả làm ảnh… Chạy lại được bất cứ lúc nào: `java tools\ThuBaoMat.java`.

**5.12. "Có người sửa thẳng trong database thì app có biết không?"** Sửa sai luật tiền thì MySQL từ chối. Sửa số tồn cho "hợp lệ" thì MySQL không biết, nhưng cộng sổ kho lại sẽ không khớp với số tồn, có câu SQL kiểm tra ở `GIAI_THICH_NGHIEP_VU.md` mục 3.14.

**5.13. "Dữ liệu khách hàng có phải tuân thủ luật không?"** Từ 1/1/2026 có Luật Bảo vệ dữ liệu cá nhân số 91/2025/QH15 và Nghị định 356/2025/NĐ-CP. Tên và SĐT khách là dữ liệu cá nhân. App làm theo các ý cơ bản: không bắt buộc nhập, chỉ người có tài khoản
mới xem được, không đưa cho bên khác, có biện pháp bảo vệ như trên. Nghị định có điều khoản riêng cho hộ kinh doanh (Điều 41), em chưa phân tích kỹ phần này.

**5.14. "Hỏng máy chủ thì sao?"** Mỗi đêm tự sao lưu, mã hoá, giữ một bản trên máy và một bản ở chỗ khác. Đã thử khôi phục từ bản sao lưu, số dòng các bảng khớp.

**5.15. "Lộ khoá JWT thì sao?"** Nghiêm trọng: người có khoá tự làm được vé mang tên bất kỳ ai. Nên khoá chỉ nằm trong `.env` trên máy chủ. Nghi là lộ thì tạo khoá mới rồi chạy lại app, mọi vé cũ hỏng hết.

## 6. Nguồn
- OWASP Top 10:2025 – https://top10.owasp.org/2025/
- OWASP Password Storage Cheat Sheet – https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html
- NIST SP 800-63B-4 (7/2025) – https://pages.nist.gov/800-63-4/sp800-63b/authenticators
- Spring Security CVE-2025-22228 (bcrypt > 72 byte) – https://spring.io/security/cve-2025-22228
- Spring Boot 4.2.0 (phát hành 19/11/2026) – https://endoflife.ai/spring-boot/4.2 ; lịch hỗ trợ 4.0/4.1 – https://www.danvega.dev/blog/spring-boot-end-of-life
- MySQL Connector/J, thuộc tính bảo mật (`sslMode`) – https://dev.mysql.com/doc/connector-j/en/connector-j-connp-props-security.html
- MySQL 8.4, tự sinh chứng chỉ SSL/RSA – https://dev.mysql.com/doc/refman/8.4/en/creating-ssl-rsa-files-using-mysql.html
- Oracle, Block Volume Encryption (AES-256) – https://docs.oracle.com/en-us/iaas/Content/Block/Concepts/blockvolumeencryption.htm
- Microsoft, Device Encryption / BitLocker – https://support.microsoft.com/help/4502379
- Cloudflare, Private web application (Tunnel + Access) – https://developers.cloudflare.com/cloudflare-one/setup/secure-private-apps/private-web-app
- age, định dạng mã hoá (X25519, ChaCha20-Poly1305) – https://age-encryption.org/v1
- Luật Bảo vệ dữ liệu cá nhân 91/2025/QH15 và Nghị định 356/2025/NĐ-CP – https://www.vcci.com.vn/tin-tuc/luat-bao-ve-du-lieu-ca-nhan-luu-y-ve-hanh-lang-phap-ly-moi-cho-doanh-nghiep

# Bảo mật của app: trả lời câu hỏi của thầy

> Câu hỏi ở buổi demo 19/12/2026: *"Security của database và backend đã thực sự chắc chắn chưa, mã hoá thế nào, phương thức gì?"*
>
> Viết cho bản ở nhánh `main`, ngày 27/12/2026. Câu nào ghi "có" đều chỉ ra được trong code hoặc cấu hình. Cái nào chưa làm thì ghi rõ là chưa làm (mục 4).

Trong file: [0. Trả lời trong 1–2 phút](#0-trả-lời-trong-12-phút) · [1. Băm, mã hoá, ký](#1-băm-mã-hoá-ký-ba-việc-khác-nhau) · [2. Từng thứ được bảo vệ thế nào](#2-từng-thứ-được-bảo-vệ-thế-nào) · [3. Đối chiếu OWASP](#3-đối-chiếu-owasp-top-102025) · [4. Còn hạn chế gì](#4-còn-hạn-chế-gì) · [5. Câu hỏi phản biện](#5-câu-hỏi-phản-biện-hay-gặp) · [6. Nguồn](#6-nguồn)

## 0. Trả lời trong 1–2 phút

> Thưa thầy, em không dám nói là chắc chắn tuyệt đối. Em bảo vệ theo nhiều lớp, và đối chiếu với danh sách 10 nhóm lỗ hổng phổ biến của OWASP bản 2025:
>
> 1. **Mật khẩu và PIN không lưu trong database.** Database chỉ có chuỗi băm bcrypt, cost 12. Từ chuỗi đó không tính ngược ra mật khẩu được, kể cả em là người quản trị cũng không đọc được.
> 2. **Đăng nhập bằng JWT.** Đăng nhập đúng thì máy chủ phát một vé sống 15 phút, ký bằng HMAC-SHA256, khoá bí mật nằm trong file cấu hình chứ không nằm trong mã nguồn. Kèm theo là một thẻ dài ngày nằm trong cookie mà JavaScript không đọc được, chỉ dùng để đổi vé mới.
> 3. **Quyền được kiểm tra ở máy chủ, trong từng chức năng.** Em có một ca kiểm thử gọi cả 69 địa chỉ của API bằng 5 loại người, 345 lần gọi, lần nào không được phép cũng bị chặn. Sau này thêm địa chỉ mới mà quên ghi ai được gọi thì ca đó báo hỏng.
> 4. **Khoá tài khoản là mất quyền ngay**, vì vé phải còn nằm trong Redis mới dùng được.
> 5. **Chống dò.** Sai 5 lần là khoá, khoá lâu dần tới 24 giờ. PIN đếm theo người bị dò nên đổi máy không ăn thua.
> 6. **Database tự giữ luật.** Sửa thẳng "đã trả nhiều hơn tổng đơn" thì PostgreSQL từ chối. Sổ kho và nhật ký thì sửa hay xoá dòng cũ đều bị từ chối.
> 7. **App vào database bằng tài khoản ít quyền** khi chạy bằng Docker, không sửa được bảng, không tắt được các khoá ở trên. Database và Redis không mở cổng ra ngoài.
>
> Chỗ còn hạn chế: bản này chưa có sẵn HTTPS, phải đặt thêm một lớp phía trước khi đưa lên Internet; chưa có xác thực hai lớp; bản sao lưu chưa được mã hoá; và người giữ mật khẩu database thì vẫn đọc được số liệu.

## 1. Băm, mã hoá, ký: ba việc khác nhau

Hội đồng hay hỏi chỗ này vì nhiều người gọi chung là "mã hoá".

| Việc | Ví dụ cho dễ nhớ | Có lấy lại được bản gốc không | App dùng ở đâu |
|---|---|---|---|
| **Băm** | Xay thịt: từ miếng thịt ra thịt xay, không từ thịt xay ghép lại miếng thịt được. Cùng một miếng thì xay ra giống nhau, nên so được | Không | Mật khẩu, PIN (bcrypt, cost 12) |
| **Mã hoá** | Bỏ thư vào két khoá lại: ai có chìa thì mở ra đọc được | Có, nếu có chìa | HTTPS, khi đưa lên Internet |
| **Ký** | Đóng dấu lên giấy: ai cũng đọc được tờ giấy, nhưng sửa một chữ là lộ vì không có con dấu để đóng lại | Không giấu gì nên không cần | Vé vào cửa (JWT, HS256) |

**Vì sao mật khẩu phải băm mà không mã hoá?** Mã hoá thì phải cất chìa ở đâu đó. Lộ chìa là lộ mật khẩu của tất cả mọi người. Máy chủ chỉ cần biết mật khẩu vừa gõ **đúng hay sai**, không cần biết nó là gì, nên băm là đủ.

**Vì sao bcrypt mà không phải SHA-256?** SHA-256 chạy quá nhanh, card đồ hoạ thử được hàng tỷ mật khẩu mỗi giây. Bcrypt cố ý chạy chậm: ở cost 12, mỗi lần so mất khoảng 0,3 giây. Người đăng nhập không thấy gì, còn kẻ dò thì mỗi giây chỉ thử được vài cái. OWASP khuyên Argon2id cho hệ thống mới, và vẫn chấp nhận bcrypt với cost từ 10 trở lên.

**Muối (salt) là gì?** Trước khi băm, máy trộn thêm một đoạn ngẫu nhiên vào mật khẩu. Mẹ và Bố lỡ đặt cùng một mật khẩu thì hai chuỗi trong database vẫn khác nhau, nên nhìn vào không biết là trùng. Đoạn ngẫu nhiên đó nằm ngay trong chuỗi băm (22 ký tự sau `$2a$12$`), không cần giữ bí mật.

**JWT có mã hoá không?** Không, chỉ ký. Ai cầm vé cũng đọc được nội dung: id, tên, SĐT, có phải quản trị viên không, giờ hết hạn. Vì vậy không để gì bí mật trong đó. Đọc được nhưng sửa thì không, sửa một chữ là chữ ký sai.

## 2. Từng thứ được bảo vệ thế nào

### 2.1. Đăng nhập

| Thứ gì | Bảo vệ thế nào | Xem ở đâu |
|---|---|---|
| Mật khẩu | bcrypt cost 12. Ít nhất 8 ký tự, từ chối loại dễ đoán (`12345678`, `matkhau123`, dãy lặp, chứa SĐT của mình), không quá 72 byte vì bcrypt chỉ dùng 72 byte đầu | `EncryptService`, `SecretRules`; cột `account.pw_hashed` |
| PIN đổi người | bcrypt như trên, 4 tới 6 số, không nhận `1111`, `1234`. Chỉ dùng được trên máy đang giữ thẻ dài ngày thật | `AuthService.switchAccount`; cột `account.pin_hashed` |
| Dò mật khẩu | Sai 5 lần trong 15 phút thì khoá cặp SĐT + máy đó: 5 phút, rồi 15 phút, 1 giờ, 24 giờ. Thêm hai mức chung trong 15 phút: một SĐT sai 50 lần, một máy sai 100 lần | `AttemptLimiter`, `AuthService.login` |
| Dò PIN | Sai 5 lần thì khoá PIN của **người bị dò**, dò từ máy nào cũng cộng chung. Lượt thử được trừ trước khi so, nên gửi nhiều yêu cầu cùng lúc cũng chỉ có 5 lần được so | `AttemptLimiter`, `AuthService.pinCounter` |
| Dò xem SĐT nào có tài khoản | Sai SĐT và sai mật khẩu báo cùng một câu, và tốn thời gian như nhau (không có tài khoản thì máy vẫn so với một chuỗi băm giả) | `AuthService` (`DUMMY_HASH`) |
| Vé vào cửa (access token) | JWT ký HS256, sống **15 phút**. Chạy thật mà khoá ký dưới 32 ký tự thì app không khởi động. Trình duyệt giữ vé trong biến, không ghi ra `localStorage` | `JWTService`, `lib/session.ts` |
| Thẻ dài ngày (refresh token) | Chuỗi ngẫu nhiên, máy chủ giữ một bản ở Redis. Nằm trong cookie `HttpOnly`, `SameSite=Strict`, `Secure`, chỉ gửi tới `/auth`. Mỗi thẻ dùng **một lần** rồi đổi. Hạn 15 ngày, dùng đều thì gia hạn, tối đa **30 ngày** | `AuthService` |
| Đổi mật khẩu, đổi PIN, khoá tài khoản | Xoá mọi vé và thẻ của người đó ở Redis, máy đang đăng nhập bị từ chối ngay ở lần gọi kế tiếp | `AuthService.revokeTokens`, `JwtAuthenticationFilter` |

### 2.2. Backend

| Thứ gì | Bảo vệ thế nào | Xem ở đâu |
|---|---|---|
| Phân quyền | Hai tầng. Tầng một: mọi địa chỉ đều phải đăng nhập, trừ 3 cái (đăng nhập, xin vé mới, đăng xuất). Tầng hai: dòng đầu mỗi hàm kiểm tra người này có vai trò gì ở **đúng cửa hàng đó**. Vai trò đọc từ database, không lấy từ vé | `SecurityConfig`, `ShopServiceExtension` |
| Cửa hàng này xem trộm cửa hàng kia | Câu truy vấn nào cũng kèm `shop_id`. Gõ đúng id đơn của quán khác thì máy trả "không tìm thấy" | `findByIdAndShopId`… |
| Nhân viên biết giá nhập | Máy chủ không gửi. Không cho lọc, sắp xếp theo giá nhập, vì lọc vài lần là đoán ra | `ProductServiceExtension.checkCostFilter` |
| Câu lệnh SQL cài vào ô tìm (SQL injection) | Chữ người dùng gõ luôn đi vào qua tham số (`:keyword`), PostgreSQL chỉ coi là chữ để tìm. Tên cột để sắp xếp thì phải nằm trong danh sách cho phép | `repository/…`, `SpecificationBuilder`, các lớp `…FilterConfig` |
| Dữ liệu gửi lên sai | Kiểm tra kiểu, độ dài, giới hạn ở máy chủ, không tin giao diện. Gói quá 2 MB bị trả lại trước khi đọc | `dto/…`, `Limits`, `RequestSizeFilter` |
| Hai người sửa cùng lúc | Khoá dòng; so số cũ trên màn hình; mã của lần bấm lưu | `nghiep-vu/NGHIEP_VU.md` mục 5.3 tới 5.7 |
| Ảnh tải lên | Xem mấy byte đầu của file chứ không tin tên file; chỉ nhận JPG, PNG, WEBP; không nhận SVG vì SVG chứa được mã chạy; tối đa 5 MB; tên file là mã ngẫu nhiên | `ImageService`, `MinioService` |
| Trang web lạ gọi vào API | Chỉ nhận đúng địa chỉ giao diện khai báo ở `CORS_ALLOWED_ORIGINS`. Đặt dấu `*` thì app không khởi động | `SecurityConfig` |
| Câu báo lỗi | Lỗi bất ngờ chỉ hiện mã `E-7K2M9P`. Chi tiết nằm trong nhật ký lỗi, chỉ quản trị viên xem | `GlobalExceptionHandler` |
| Truy vết | Bảng `action_history`: ai, lúc nào, đổi từ bao nhiêu thành bao nhiêu. Không có API sửa hay xoá, không ghi mật khẩu hay PIN | `ActionHistoryService` |
| Đọc ảnh bằng AI | Khoá Gemini nằm ở máy chủ, trình duyệt không thấy. AI chỉ trả về danh sách để người dùng xem lại, không ghi được gì. Chữ trong ảnh được dặn là "dữ liệu, không phải yêu cầu" | `GeminiService`, `ProductAiService` |
| Cấu hình sai khi chạy thật | Khoá JWT ngắn, mật khẩu quản trị dễ đoán, CORS mở cho tất cả: app **từ chối khởi động** | `JWTService`, `AdminInitializer`, `SecurityConfig` |

### 2.3. Database

| Thứ gì | Bảo vệ thế nào | Xem ở đâu |
|---|---|---|
| Luật về tiền và kho | 24 ràng buộc CHECK: tổng = tiền hàng − giảm giá; đã trả ≤ tổng; thành tiền = làm tròn(giá × số lượng); dòng bán trong sổ kho phải âm… | `V0014`, `V0015` |
| Sổ kho, nhật ký bị sửa lén | Trigger từ chối mọi câu UPDATE, DELETE, TRUNCATE trên hai bảng này | `V0015`, `V0016` |
| Trùng đơn, trùng phiếu nhập, trừ kho hai lần | Ràng buộc UNIQUE | `uq_sale_order_client_request`, `uq_stock_sale_order_product_type` |
| Dữ liệu cửa hàng này nối nhầm sang cửa hàng kia | Khoá ngoại ghép hai cột `(id, shop_id)`, ví dụ dòng sổ kho chỉ trỏ được tới sản phẩm cùng cửa hàng | `fk_stock_product` |
| Tài khoản app dùng để nối database | Bản Docker: `thesis_app`, chỉ đọc, thêm, sửa, xoá dữ liệu. Không tạo, sửa, xoá được bảng, không tắt được trigger. Tài khoản chủ chỉ dùng lúc khởi động để tạo bảng | `backend/docker/postgres/01-app-user.sh` |
| Cổng database, Redis | Bản Docker không mở ra ngoài, kể cả với chính máy đó | `docker-compose.yaml` |
| Khoá JWT, mật khẩu database | Trong file `backend/.env.production`, không đưa lên Git, không nằm trong image | `.gitignore`, `.dockerignore` |

Đã thử bằng tài khoản `thesis_app`: `DELETE FROM stock` bị trigger chặn; `ALTER TABLE`, `DROP TABLE`, `TRUNCATE`, tạo tài khoản mới, đọc file trên máy đều bị PostgreSQL từ chối.

### 2.4. Giao diện

| Thứ gì | Bảo vệ thế nào | Xem ở đâu |
|---|---|---|
| Mã độc cài vào tên khách, ghi chú (XSS) | Lớp 1: React tự biến `<script>` thành chữ, hiện ra chứ không chạy. Lớp 2: header CSP, trình duyệt chỉ chạy script có đúng mã ngẫu nhiên của lần tải trang đó, kẻ cài không đoán được mã nên script không chạy | `proxy.ts` |
| Thư viện, phông chữ | Đóng gói sẵn lúc build, không tải từ trang ngoài lúc chạy | `app/fonts/`, `package-lock.json` |
| Trang khác nhúng app vào khung để lừa bấm | `frame-ancestors 'none'`, `X-Frame-Options: DENY` | `proxy.ts`, `next.config.ts` |
| Yêu cầu giả từ trang khác (CSRF) | Vé nằm ở header do code tự gắn, trình duyệt không tự gửi. Cookie duy nhất thì đặt `SameSite=Strict` | `lib/api.ts`, `AuthService` |
| Ảnh do người dùng tải lên | Đi qua một trang của mình: chỉ nhận đúng dạng đường dẫn, loại file lấy theo đuôi, kèm header không cho chạy mã | `app/files/[...path]/route.ts` |
| Giỏ hàng nháp có tên, SĐT khách | Xoá khi đăng xuất | `lib/cart.ts` |
| Đổi người rồi mà số liệu người trước còn trên màn hình | Dựng lại toàn bộ trang | `components/auth/role-guard.tsx` |
| Khách nhìn thấy giá nhập | Che bằng `••••••`, bấm xem từng món, tự che sau 30 giây. Đây chỉ là che mắt, không phải phân quyền | `use-cost-reveal.ts` |

## 3. Đối chiếu OWASP Top 10:2025

| Nhóm | App làm gì | Còn thiếu |
|---|---|---|
| **A01** Phân quyền hỏng | Kiểm tra ở máy chủ, mặc định chặn, theo từng cửa hàng. Test `ApiPermissionTest` thử 69 API × 5 loại người = 345 trường hợp | – |
| **A02** Cấu hình sai | Không có tài khoản, mật khẩu, khoá mặc định; cấu hình yếu thì app từ chối chạy; Swagger và in SQL tắt sẵn; có CSP | HTTPS và HSTS chưa kèm sẵn (mục 4, số 1) |
| **A03** Thư viện ngoài | Phiên bản khoá trong `pom.xml` và `package-lock.json` | Spring Boot 4.0 hết hỗ trợ miễn phí cuối năm 2026 (mục 4, số 6) |
| **A04** Mã hoá yếu | bcrypt 12, HS256, khoá ngẫu nhiên | Bản sao lưu chưa mã hoá (mục 4, số 3) |
| **A05** Cài lệnh | Truy vấn dùng tham số; React và CSP | – |
| **A06** Thiết kế thiếu an toàn | Luật nghiệp vụ viết ra giấy trước, transaction, khoá dòng, ràng buộc trong database | – |
| **A07** Đăng nhập yếu | Giới hạn số lần sai, chặn mật khẩu dễ đoán, thu hồi được phiên, tối đa 30 ngày | Chưa có xác thực hai lớp (mục 4, số 2) |
| **A08** Dữ liệu, mã bị sửa lén | Chữ ký JWT; Flyway so lại dấu vết các file tạo bảng; sổ kho và nhật ký chỉ thêm được | – |
| **A09** Không có nhật ký, không cảnh báo | Nhật ký thao tác, nhật ký tài khoản, nhật ký lỗi, ghi lại lần bị khoá vì dò | Chưa tự gửi cảnh báo qua email hay tin nhắn |
| **A10** Xử lý lỗi sai | Một chỗ bắt mọi lỗi, hỏng giữa chừng thì quay về như cũ, không lộ chi tiết | – |

## 4. Còn hạn chế gì

Xếp theo mức nên làm trước:

1. **Chưa có HTTPS kèm sẵn.** Chạy trên một máy, mở bằng `localhost` thì dữ liệu không ra mạng nên không sao. Mở cho điện thoại trong Wi-Fi nhà thì người dùng chung Wi-Fi có thể xem được dữ liệu đi qua. Đưa lên Internet thì **bắt buộc** đặt thêm một lớp phía trước (Caddy, Nginx, hoặc Cloudflare Tunnel) rồi để `COOKIE_SECURE=true`.
2. **Chưa có xác thực hai lớp** (mật khẩu + mã trên điện thoại). Quán có bố mẹ lớn tuổi, thêm một bước là thêm khó. Đã bù bằng giới hạn số lần sai. Nếu làm thì nên làm cho quản trị viên trước.
3. **Bản sao lưu chưa được mã hoá.** File sao lưu có tên và SĐT khách, phải cất chỗ an toàn. Chưa có lịch sao lưu tự động.
4. **Người giữ mật khẩu database đọc được số liệu.** Phân quyền trong app không chặn được người mở thẳng database. Quản trị viên là người phải tin được.
5. **Tên, SĐT khách trong database không mã hoá riêng.** Mã hoá từng cột thì không tìm theo tên hay SĐT được nữa.
6. **Spring Boot 4.0.10 hết hỗ trợ miễn phí ngày 31/12/2026.** Để nguyên tới khi bảo vệ xong, vì đổi phiên bản sát ngày dễ sinh lỗi. Trước khi quán dùng thật thì nâng lên nhánh mới rồi chạy lại 85 test.
7. **App dùng tài khoản quản trị của kho ảnh MinIO.** Kho ảnh chỉ có ảnh sản phẩm nên rủi ro thấp. Làm kỹ hơn thì tạo tài khoản riêng chỉ có quyền ở đúng một ngăn.
8. **Chạy bằng Docker Desktop thì máy chủ có thể thấy mọi người chung một địa chỉ máy**, nên mức đếm "theo máy" thành đếm chung. Vẫn còn đếm theo từng SĐT.
9. **Nhân viên biết giá nhập trên phiếu mình lập**, vì chính tay họ gõ giá đó.

## 5. Câu hỏi phản biện hay gặp

**5.1. "Có người lấy được nguyên file database thì sao?"** Mật khẩu và PIN thì không đọc ra được, chỉ có thể thử từng cái, mỗi lần mất khoảng 0,3 giây. PIN chỉ có 4 số nên thử hết được, nhưng PIN không đăng nhập được, phải có máy đã đăng nhập sẵn. Tên, SĐT khách và số liệu bán hàng thì đọc được, vì vậy em lo chặn từ ngoài: không mở cổng database, app dùng tài khoản ít quyền.

**5.2. "JWT khác session chỗ nào? Đã kiểm ở Redis rồi thì dùng JWT làm gì nữa?"** Session thì máy chủ phải nhớ "mã này là của ai". JWT thì trên vé đã ghi sẵn tên và id, có chữ ký để không ai sửa được. Bản này dùng cả hai: chữ ký để biết vé thật và lấy được tên người dùng mà không phải hỏi database, còn Redis để thu hồi được vé. Nói thật thì chỉ dùng session lưu ở Redis cũng làm được việc này. Dùng JWT có cái lợi là sau này thêm một dịch vụ khác, nó tự kiểm được chữ ký mà không cần hỏi máy chủ chính.

**5.3. "JWT đã phát ra thì không thu hồi được, vậy đăng xuất, khoá tài khoản kiểu gì?"** Vé phải còn nằm trong Redis mới dùng được. Đăng xuất, đổi mật khẩu hay bị khoá thì vé bị xoá khỏi Redis, lần gọi kế tiếp là bị từ chối, dù chữ ký vẫn đúng.

**5.4. "Trang bị cài mã độc thì vé có bị lấy không?"** Vé nằm trong một biến của trang, không nằm ở `localStorage`, nên khó lấy hơn. Quan trọng hơn là chặn để mã độc không chạy được: React không chạy chữ người dùng gõ, và CSP chỉ cho chạy script có đúng mã ngẫu nhiên. Lỡ lộ thì vé cũng chỉ sống 15 phút, còn thẻ dài ngày nằm trong cookie HttpOnly, JavaScript không đọc được.

**5.5. "Sao lại tắt CSRF?"** Kiểu tấn công này dựa vào việc trình duyệt **tự động gửi cookie** khi trang lạ bấm hộ. App của em nhận ra người dùng bằng vé ở header, code phải tự gắn vào, trình duyệt không tự gửi. Cookie duy nhất thì đặt `SameSite=Strict`, trang khác gọi tới là trình duyệt không kèm cookie.

**5.6. "CORS là gì, có phải để bảo mật máy chủ không?"** CORS là danh sách trang web được phép đọc câu trả lời của API **từ trong trình duyệt**. Nó bảo vệ người dùng khi lỡ mở một trang lạ. Nó không chặn được người dùng công cụ khác gọi thẳng API, việc đó phải nhờ vé đăng nhập và phân quyền.

**5.7. "Em chống SQL injection, XSS thế nào?"** SQL: gõ `' OR '1'='1` vào ô tìm thì app đi tìm sản phẩm có đúng dòng chữ đó, và ra 0 kết quả, vì chữ người dùng gõ đi vào qua tham số chứ không ghép vào câu lệnh. XSS: đặt tên khách là `<script>…</script>` thì trang hiện nguyên dòng chữ đó.

**5.8. "Ẩn nút trên giao diện là phân quyền rồi à?"** Không ạ, chỉ để màn hình gọn. Nhân viên gọi thẳng API doanh thu vẫn bị trả 403.

**5.9. "Nhân viên nghỉ việc, hoặc mất điện thoại đang đăng nhập?"** Nghỉ việc: quản trị viên khoá tài khoản, thao tác kế tiếp trên điện thoại đó bị đẩy ra ngay. Mất máy: đặt lại mật khẩu, mọi máy đang đăng nhập tài khoản đó đều bị thoát.

**5.10. "PIN 4 số thì dò mấy phút là ra?"** Mỗi người bị dò chỉ được sai 5 lần rồi khoá, càng sai càng khoá lâu, tính ra mỗi ngày thử được khoảng 20 số trong 10.000 số. Mà muốn thử PIN thì phải có máy đã đăng nhập bằng mật khẩu.

**5.11. "Em kiểm tra bảo mật bằng cách nào?"** Hai cách. Test tự động cho từng luật (khoá sau 5 lần, đổi mật khẩu thì vé cũ hỏng, gửi 20 lần cùng lúc cũng chỉ được thử 5 lần…). Và chạy app thật rồi đóng vai người phá: gọi hết 69 API bằng 5 loại người, gửi vé giả, gửi file giả làm ảnh, gửi gói 3 MB vào trang đăng nhập.

**5.12. "Có người sửa thẳng trong database thì app có biết không?"** Sửa sai luật tiền thì PostgreSQL từ chối. Sửa hay xoá sổ kho, nhật ký thì cũng bị từ chối. Người có tài khoản chủ của database vẫn tắt được các khoá đó, nên tài khoản chủ chỉ người quản trị giữ, app thì dùng tài khoản khác.

**5.13. "Lộ khoá JWT thì sao?"** Vẫn chưa vào được ngay, vì vé tự làm không có trong Redis. Nhưng phải đổi khoá ngay, vì đó là một lớp bảo vệ đã mất. Đổi khoá thì mọi người phải đăng nhập lại.

**5.14. "Vì sao không cho mật khẩu vào image Docker?"** Image là một gói file, ai có image cũng mở ra đọc được từng lớp bên trong, kể cả file đã xoá ở lớp sau. Đẩy image lên chỗ dùng chung là lộ. Nên mật khẩu nằm ở file riêng, Docker chỉ nạp vào lúc chạy.

**5.15. "Dữ liệu khách hàng có phải tuân thủ luật không?"** Từ 1/1/2026 có Luật Bảo vệ dữ liệu cá nhân số 91/2025/QH15 và Nghị định 356/2025/NĐ-CP. Tên và SĐT khách là dữ liệu cá nhân. App làm theo các ý cơ bản: không bắt buộc nhập, chỉ người có tài khoản mới xem được. Riêng chức năng đọc ảnh có gửi ảnh sang Google, nên chỉ dùng cho bảng giá hàng hoá. Em chưa phân tích kỹ phần áp dụng cho hộ kinh doanh.

## 6. Nguồn

- OWASP Top 10:2025 – https://top10.owasp.org/2025/
- OWASP Password Storage Cheat Sheet – https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html
- NIST SP 800-63B-4 (7/2025) – https://pages.nist.gov/800-63-4/sp800-63b/authenticators
- Spring Security CVE-2025-22228 (bcrypt > 72 byte) – https://spring.io/security/cve-2025-22228
- Lịch hỗ trợ Spring Boot 4.0/4.1 – https://www.danvega.dev/blog/spring-boot-end-of-life
- Luật Bảo vệ dữ liệu cá nhân 91/2025/QH15 và Nghị định 356/2025/NĐ-CP – https://www.vcci.com.vn/tin-tuc/luat-bao-ve-du-lieu-ca-nhan-luu-y-ve-hanh-lang-phap-ly-moi-cho-doanh-nghiep

# "App" trên điện thoại + truy cập từ xa khi cài ở máy quán (Cách 1) – kèm bảo mật & mã hoá

> Câu hỏi (19/12/2026): *"Ngoài web, cần triển khai dưới dạng app (đề phòng chủ quán đi giao hàng xa). Giao diện đã làm kiểu web nhưng hợp
> với điện thoại. Nếu cài ở trường hợp 1 (máy PC của khách) thì xử lý thế nào? Rất cẩn thận phần security, mã hoá dữ liệu."*
> Áp dụng cho bản refactor `E:\thesis`. Đọc sau `HUONG_DAN_WINDOWS.md` (máy quán đã chạy dịch vụ `qlbh`).

## 0. Trả lời ngắn

1. **Không cần viết app riêng.** Từ khi thiết kế đã chốt "Web responsive thay vì app mobile riêng" (D02, `design/decisions.md`); giao diện bản
   refactor dùng Bootstrap 5 + thẻ viewport + `@media` nên hiển thị tốt trên điện thoại. Phiên 19/12 thêm **manifest + biểu tượng**
   (`frontend/assets/manifest.json`, `frontend/assets/icons/`) và thẻ `<link rel="manifest">` vào 7 trang → điện thoại **"cài" được như app**
   (PWA – Progressive Web App): có biểu tượng trên màn hình chính, mở toàn màn hình, không thanh địa chỉ.
2. **Cách 2 (cloud)**: app dùng ngay bằng địa chỉ `https://<tên-miền>` – làm luôn mục 6 của file này.
3. **Cách 1 (máy quán)**: điện thoại ở xa **không nên** gọi thẳng vào PC (mục 1). Dùng **Cloudflare Tunnel** – phần mềm `cloudflared` trên PC
   tự nối **ra ngoài** tới Cloudflare, nên **không mở cổng nào trên router** – và đặt **Cloudflare Access** đứng chắn trước: chỉ email trong danh sách,
   nhận đúng mã OTP mới tới được trang đăng nhập của ứng dụng.
4. **Nhiều lớp bảo vệ:** (a) Access (OTP email) → (b) đăng nhập ứng dụng (SĐT + mật khẩu bcrypt, JWT 15 phút, phân quyền theo vai trò) →
   (c) ứng dụng và MySQL chỉ nghe `127.0.0.1`. **Mã hoá:** HTTPS (TLS) trên đường đi, đường hầm mã hoá tới PC, ổ đĩa PC mã hoá BitLocker,
   bản sao lưu ra ngoài mã hoá age. Điểm cần biết: Cloudflare giải mã HTTPS ở máy chủ của họ (mục 7.2).
5. **Chi phí:** Tunnel + Access gói Free (Access miễn phí tới 50 người dùng); **phải có 1 tên miền** (mua, trả phí hằng năm) đưa DNS về Cloudflare.

---

## 1. Vì sao không cho điện thoại vào thẳng `http://<IP máy quán>:8080`

| Cách "thẳng" | Vấn đề |
|---|---|
| Mở cổng (port forwarding) 8080 trên router | PC quán và trang đăng nhập phơi ra **toàn Internet**; bot gõ cửa cả ngày (ứng dụng có khoá sau 5 lần sai, nhưng tốt nhất là không cho bot chạm tới); IP nhà mạng thay đổi; nhiều gói Internet gia đình đứng sau NAT của nhà mạng (CGNAT) nên mở cổng cũng không vào được |
| Chỉ dùng trong Wi-Fi quán bằng HTTP | Đi giao hàng xa thì **không dùng được**; dữ liệu đi **không mã hoá** (ai có mật khẩu Wi-Fi bắt được gói tin); phải đặt `COOKIE_SECURE=false` (cookie đăng nhập gửi bằng HTTP); trình duyệt **không cho cài PWA** trên trang HTTP (PWA cần HTTPS) |
| **Cloudflare Tunnel + Access (chọn)** | Không mở cổng; HTTPS có chứng chỉ thật; người lạ bị chặn ở Cloudflare trước khi chạm tới PC; dùng được ở mọi nơi có 4G |

## 2. Kiến trúc và cái gì được mã hoá ở đâu

```
                        (1) HTTPS – TLS 1.2/1.3             (2) đường hầm mã hoá, do PC NỐI RA
Điện thoại (4G/Wi-Fi) ───────────────────────▶ Cloudflare ◀══════════════════════════ cloudflared (dịch vụ Windows trên PC quán)
   app PWA                                    │ Access: email trong danh sách?                 │ (3) http://127.0.0.1:8080 – không rời PC
                                              │ + mã OTP gửi về email                          ▼
                                              │                                   dịch vụ "qlbh" (chỉ nghe 127.0.0.1)
                                              │                                                │ (4) localhost:3306, TLS mặc định
Trình duyệt trên PC quán ── http://localhost:8080 (không qua Internet) ────────────────────────┤
                                                                                   dịch vụ MySQL84 (chỉ nghe 127.0.0.1)
                                                                                   ổ đĩa mã hoá BitLocker (5)
```
Router của quán **không cần mở cổng nào**: kết nối (2) do PC chủ động tạo ra ngoài, giống như PC mở một trang web.

## 3. Chuẩn bị (1 lần)
- **Tên miền**: mua ở nhà đăng ký bất kỳ (hoặc mua ngay trong Cloudflare), rồi trong Cloudflare chọn **Add a domain** và làm theo hướng dẫn đổi
  *nameserver* ở nơi mua. Tên miền miễn phí kiểu `*.duckdns.org` **không dùng được** cho Tunnel (Cloudflare yêu cầu tên miền nằm trên tài khoản Cloudflare).
- **Tài khoản Cloudflare** (gói Free) và **Zero Trust** (chọn gói Free khi được hỏi).
- **Danh sách email** của những người được dùng (bố, mẹ, con gái, nhân viên). Mỗi người phải mở được email trên điện thoại để nhận mã.
- Máy quán đã chạy dịch vụ `qlbh` và `netstat -ano | findstr :8080` chỉ thấy `127.0.0.1:8080` (`HUONG_DAN_WINDOWS.md` mục 5–6).

## 4. Tạo đường hầm + lớp khoá Access (trình hướng dẫn "Private web application" của Cloudflare)
Cloudflare có sẵn một trình hướng dẫn làm **cả 3 việc một lúc**: tạo đường hầm, gắn tên miền, tạo luật Access bằng mã OTP email.
(Tên menu có thể thay đổi theo thời gian; nếu khác, xem tài liệu gốc ở mục 11.)

1. Cloudflare dashboard → **Zero Trust** (Cloudflare One) → tab **Get Started** → mục *Set up secure access to private apps from any browser* → **Get started**
   → *Connect a private web application* → **Continue** → **Continue**.
2. **Define your application:** tên `qlbh`; hostname/IP: **`127.0.0.1`**; giao thức **HTTP**; cổng **8080** → Continue.
   (HTTP ở chặng này là bình thường: chặng (3) nằm trọn trong PC.)
3. **Select a public domain:** chọn tên miền, subdomain ví dụ `banhang` → địa chỉ app là `https://banhang.<tên-miền>` → Continue.
4. **Add your first policy:** nhập email từng người được phép → Continue (Cloudflare tạo luật "đúng email + nhập đúng mã OTP").
5. **Assign a tunnel:** đặt tên mới, ví dụ `qlbh-may-quan` → Continue.
6. **Deploy your tunnel:** chọn **Windows** → chép các lệnh Cloudflare hiện ra → trên **máy quán** mở **Command Prompt bằng quyền Administrator** → dán chạy
   (lệnh cài `cloudflared` thành **dịch vụ Windows** kèm một **token**) → chờ trạng thái *Connected* → Continue.
7. **Review** → **Test login**: nhập email trong danh sách → *Send me a code* → nhập mã nhận qua email → thấy trang đăng nhập của QLBH là xong.

> 🔑 **Token của đường hầm là bí mật**: ai có token chạy được đường hầm này (giả làm máy quán). Không chụp màn hình, không gửi qua Zalo.
> Lỡ lộ: trong trang quản lý tunnel chọn làm mới (refresh/rotate) token rồi cài lại dịch vụ với token mới.

**Kiểm tra trên máy quán** (PowerShell): `Get-Service cloudflared` → *Running*. Khởi động lại máy → không ai đăng nhập Windows → điện thoại vẫn vào được.

## 5. Tinh chỉnh bảo mật trong Cloudflare (10 phút)
- **Thời gian phiên Access:** Access → Applications → `qlbh` → sửa *Session Duration* (mặc định **24 giờ**, chọn được từ "hết ngay" tới **1 tháng**;
  có thể đặt riêng theo từng luật). Gợi ý: 24 giờ – 1 tuần. Ngắn = an toàn hơn khi mất máy nhưng phải nhập mã email thường xuyên hơn.
- **Không lưu đệm (cache) nội dung app ở Cloudflare:** **Cache Rules** (nằm trong mục Caching hoặc Rules tuỳ giao diện) → tạo luật: *Hostname* bằng `banhang.<tên-miền>` → **Bypass cache**.
  Lợi ích: Cloudflare không giữ bản sao file nào của app; cập nhật phiên bản mới thì điện thoại nhận ngay (không phải *Purge cache*).
- **HTTPS chặt:** SSL/TLS → Edge Certificates → bật **Always Use HTTPS**, *Minimum TLS Version* = **1.2**.
- (Tuỳ chọn) Thay mã OTP email bằng đăng nhập Google (Zero Trust → mục Authentication / Identity providers → thêm Google) nếu cả nhà dùng Gmail.

## 6. Cài "app" lên điện thoại (Cách 1 và Cách 2 giống nhau)
**Android (Chrome):** mở `https://banhang.<tên-miền>` (Cách 2: `https://<tên-miền>`) → (Cách 1) nhập email + mã Access → đăng nhập QLBH →
menu ⋮ → **Cài đặt ứng dụng** / **Thêm vào màn hình chính** → có biểu tượng "Bán hàng" (mái nhà + tường gạch), mở ra toàn màn hình.
Chrome cho cài từ menu mà không cần *service worker* (từ Chrome 108 trên điện thoại) – nên app này cố ý không có service worker.

**iPhone (Safari, iOS 26 trở lên):** mở địa chỉ → đăng nhập như trên → nút ⋯ cạnh thanh địa chỉ → **Chia sẻ** → **Thêm vào MH chính** →
giữ bật công tắc **Open as Web App** ("mở dưới dạng ứng dụng web" – chữ tiếng Việt trên máy có thể hơi khác) → **Thêm**.
- App trên màn hình chính có **kho cookie riêng**, tách khỏi Safari → lần đầu mở app phải nhập lại mã Access và đăng nhập lại QLBH.
- Nếu sau khi nhập mã Access mà app không quay về trang QLBH (iPhone có lúc mở trang đăng nhập của tên miền khác trong một cửa sổ phụ):
  xoá biểu tượng, thêm lại và **tắt** công tắc *Open as Web App* → biểu tượng mở bằng Safari (vẫn dùng tốt, chỉ còn thanh địa chỉ).

**Chung:**
- Điện thoại **dùng chung/của nhân viên**: bỏ tích **"Ghi nhớ đăng nhập"** ở trang đăng nhập (mặc định đang tích) → đóng app là hết phiên.
  Điện thoại riêng của chủ, có khoá màn hình: có thể để tích (giữ đăng nhập 7 ngày kể từ lần dùng gần nhất).
- Lâu không dùng mà app báo *"Không kết nối được máy chủ"* trong khi mạng vẫn tốt: thường là **phiên Access đã hết hạn** → vuốt xuống tải lại trang
  (hoặc tắt/mở lại app) → Cloudflare hỏi email + mã → dùng tiếp.
- App **không chạy offline**: mất 4G (Cách 1: hoặc PC quán tắt/mất mạng) thì không bán trên điện thoại được → ghi tạm ra giấy, nhập lại sau (rủi ro đã ghi ở D02).
- Xuất Excel/in sổ nên làm trên máy tính.
- **Thử đủ trên từng điện thoại trước khi nhập dữ liệu thật:** mở app → mã Access → đăng nhập → bán 1 đơn thử → tắt app, mở lại → hôm sau mở lại.

## 7. Bảo mật và mã hoá – từng lớp

### 7.1. Bảng tổng hợp

| Lớp | Bảo vệ bằng gì (thuật toán) | Ghi chú / giới hạn |
|---|---|---|
| (1) Điện thoại ↔ Cloudflare | **HTTPS – TLS 1.2/1.3**, chứng chỉ do Cloudflare cấp tự động cho tên miền | Bật Always Use HTTPS + TLS tối thiểu 1.2 (mục 5) |
| (2) Cloudflare ↔ PC | Đường hầm **mã hoá** do `cloudflared` nối **ra ngoài**; không cổng nào mở vào PC | Token đường hầm là bí mật (mục 4) |
| (3) `cloudflared` → ứng dụng | `127.0.0.1` – dữ liệu không rời PC | Ứng dụng chỉ nghe `127.0.0.1` (`--server.address`), máy khác trong Wi-Fi không gõ cửa được |
| (4) Ứng dụng → MySQL | `localhost`; Connector/J mặc định `sslMode=PREFERRED` → **TLS** với chứng chỉ MySQL tự sinh (đã thử: kết nối cục bộ dùng `TLS_AES_256_GCM_SHA384`) | MySQL chỉ nghe `127.0.0.1`; tài khoản `qlbh_app` chỉ có quyền trên CSDL `qlbh` |
| Ai được vào – lớp ngoài | **Cloudflare Access**: email trong danh sách + **mã OTP** gửi qua email; phiên Access 24 giờ (tuỳ chỉnh) | Người lạ, bot dò mật khẩu bị chặn ở Cloudflare, không chạm tới PC |
| Ai được vào – lớp trong | Đăng nhập **SĐT + mật khẩu** (băm **bcrypt cost 12**, không giải ngược được) → **JWT ký HMAC-SHA** (khoá 64 ký tự → HS512) sống 15 phút + refresh token ngẫu nhiên trong cookie **HttpOnly, Secure, SameSite=Strict** (7 ngày, dùng liên tục tối đa 30 ngày thì phải gõ lại mật khẩu); sai 5 lần thì khoá, càng sai càng khoá lâu; phân quyền ADMIN/CHỦ/NHÂN VIÊN **ở server** | Khoá tài khoản, đổi mật khẩu, đổi PIN có hiệu lực **ngay ở yêu cầu kế tiếp** trên mọi máy (`JwtAuthFilter` đọc lại tài khoản từ CSDL, so số phiên bản) |
| (5) Dữ liệu nằm trên PC | **BitLocker / Device Encryption** (XTS-AES) cho cả ổ C: (`HUONG_DAN_WINDOWS.md` mục 9); mật khẩu/khoá cấu hình trong `C:\QLBH` chỉ Administrators + SYSTEM đọc được | Máy bật lên vẫn tự giải mã (TPM) → mật khẩu Windows là lớp kế tiếp |
| Bản sao lưu | Bản trong máy: `.zip` trên ổ đã mã hoá; bản ra ngoài (USB/Drive): **age** = X25519 + ChaCha20-Poly1305 (mã hoá có xác thực) | Khoá bí mật age cất 2 nơi, không để trong `C:\QLBH` |
| Dữ liệu trên điện thoại | Access token trong **sessionStorage** (đóng app là mất); refresh token trong cookie HttpOnly (JavaScript không đọc được); **không service worker → không lưu bản sao dữ liệu bán hàng nào** | Giỏ hàng nháp (kể cả **tên/SĐT khách**) được lưu trong `localStorage` của trình duyệt (`sale.js`) – xoá khi lưu đơn, xoá giỏ, đăng xuất hoặc tài khoản bị khoá |

### 7.2. Cloudflare "thấy" được gì? (nói thật với thầy)
HTTPS kết thúc ở máy chủ Cloudflare rồi mới đi vào đường hầm, nên về kỹ thuật **Cloudflare đọc được nội dung yêu cầu** (đơn hàng, tên/SĐT khách)
trong lúc chuyển tiếp – giống mọi dịch vụ proxy/CDN. Đó là đánh đổi để có HTTPS + Access miễn phí mà không mở cổng. Nếu cửa hàng không chấp nhận
bên thứ ba thấy dữ liệu, dùng giải pháp **mã hoá đầu-cuối** kiểu VPN (mục 9) – đổi lại phức tạp hơn hoặc mất phí.
Về pháp lý: tên + SĐT khách là dữ liệu cá nhân (Luật BVDLCN 91/2025/QH15, hiệu lực 1/1/2026); khi dùng dịch vụ bên ngoài để chuyển dữ liệu,
cửa hàng nên biết và đồng ý. Em chưa phân tích chi tiết nghĩa vụ của hộ kinh doanh theo Nghị định 356/2025/NĐ-CP (không phải tư vấn pháp lý).

### 7.3. Khi có sự cố – làm theo thứ tự
| Tình huống | Làm gì |
|---|---|
| **Mất điện thoại / nhân viên nghỉ** | (1) ADMIN **khoá tài khoản** người đó trong trang Quản trị → yêu cầu kế tiếp của điện thoại đó bị từ chối ngay, refresh token bị huỷ. (2) Cloudflare: xoá email khỏi luật Access + **Revoke** phiên của người đó (Zero Trust → Users → chọn người → Revoke; hoặc Access → Applications → `qlbh` → *Revoke existing tokens* để thu hồi phiên của tất cả). (3) Người vẫn làm (chỉ mất máy): ADMIN đặt lại mật khẩu + PIN rồi mở khoá. (4) Muốn chắc chắn: `Restart-Service qlbh` → mọi phiên đăng nhập ứng dụng bị huỷ |
| Nghi lộ mật khẩu ADMIN/CHỦ | Đổi mật khẩu: các máy khác đang đăng nhập bằng tài khoản đó bị đẩy ra ngay. Rồi mở nhật ký xem trong thời gian đó có ai làm gì không |
| Nghi lộ file `qlbh-service.xml` (có mật khẩu MySQL + `JWT_SECRET`) | Đổi mật khẩu `qlbh_app` trong MySQL (`ALTER USER 'qlbh_app'@'localhost' IDENTIFIED BY '...';`), tạo `JWT_SECRET` mới, sửa XML → `Restart-Service qlbh` |
| Nghi lộ token đường hầm | Làm mới token trong trang tunnel → cài lại dịch vụ `cloudflared` với token mới |
| **PC bị trộm / hỏng ổ** | Ổ đã mã hoá → kẻ trộm không đọc được file CSDL. Cài PC mới theo `HUONG_DAN_WINDOWS.md`, khôi phục từ bản sao lưu ngoài máy (age), tạo tunnel mới, xoá tunnel cũ, đổi mọi mật khẩu |
| Quán mất Internet | PC vẫn bán qua `http://localhost:8080`; điện thoại tạm không dùng được; có mạng lại thì đường hầm tự nối lại |

## 8. Những gì trong code giúp/chưa giúp phần này
- ✅ Đã có: phân quyền ở server, khoá tài khoản tức thì, cookie refresh HttpOnly/Secure/SameSite, lỗi 500 không lộ chi tiết khi `APP_ENV=production`,
  ứng dụng đọc cấu hình bí mật từ biến môi trường.
- ✅ Thêm phiên 19/12 (không sửa Java): manifest + biểu tượng PWA; cấu hình triển khai tắt Swagger, tắt in SQL, chỉ nghe `127.0.0.1`.
- ✅ Thêm 25/12: giới hạn đăng nhập sai và PIN sai; mật khẩu ≥ 8 ký tự, chặn loại dễ đoán và loại dài quá 72 byte; đổi mật khẩu thì các máy khác
  bị đẩy ra; Bootstrap/Chart.js/font đặt sẵn trong dự án; đăng xuất thì xoá giỏ nháp; nhật ký ai sửa tiền, sửa kho.
  Danh sách đầy đủ: `design/NHAT_KY_SUA_LOI.md`.

## 9. Phương án khác (để so sánh khi bảo vệ)
| Phương án | Mã hoá đầu-cuối? | Ưu | Nhược |
|---|---|---|---|
| **Cloudflare Tunnel + Access** (chọn) | Không (Cloudflare giải mã ở giữa) | Miễn phí (≤ 50 người dùng Access), không mở cổng, có lớp OTP, cài app PWA được | Cần tên miền; phụ thuộc Cloudflare |
| Tailscale (VPN dạng lưới) | Có (WireGuard) | Rất dễ cài, không mở cổng | Gói Personal miễn phí **chỉ cho mục đích phi thương mại** → cửa hàng phải mua gói doanh nghiệp; mỗi điện thoại cài thêm app VPN |
| WireGuard tự dựng | Có | Miễn phí, tự kiểm soát | Cần IP công khai + mở 1 cổng UDP (hoặc thuê thêm máy chủ làm trạm trung chuyển); khó với người không chuyên |
| Mở cổng router | Không (trừ khi tự làm HTTPS) | Không cần dịch vụ ngoài | Phơi PC ra Internet, CGNAT, IP đổi – **không khuyến nghị** |
| Chuyển sang Cách 2 (cloud) | HTTPS tới máy chủ của mình | Không phụ thuộc PC quán | Dữ liệu nằm ở trung tâm dữ liệu (ổ AES-256); cần quản trị Linux |

## 10. Kiểm tra cuối trước khi bàn giao
- [ ] `netstat -ano | findstr ":8080 :3306"` chỉ thấy `127.0.0.1`; router **không** có luật port forwarding nào cho PC quán
- [ ] Mở `https://banhang.<tên-miền>` bằng email **không** nằm trong danh sách → bị chặn ở Cloudflare
- [ ] `https://banhang.<tên-miền>/swagger-ui.html` (sau khi qua Access) → 404
- [ ] Mỗi điện thoại: cài app, đăng nhập, bán thử, tắt/mở lại được; đã thử quy trình **mất điện thoại** (khoá tài khoản + Revoke) trên 1 máy
- [ ] BitLocker/Device Encryption: `manage-bde -status C:` → *Protection On*; khoá khôi phục cất ngoài máy
- [ ] Token đường hầm, khoá age, mật khẩu ADMIN nằm trong trình quản lý mật khẩu của chủ quán, không nằm trong tin nhắn/ảnh chụp

## 11. Nguồn
- Cloudflare – Private web application (trình hướng dẫn Tunnel + Access + OTP): https://developers.cloudflare.com/cloudflare-one/setup/secure-private-apps/private-web-app
- Cloudflare – Tunnel setup (cần tên miền trên Cloudflare; token): https://developers.cloudflare.com/tunnel/setup
- Cloudflare – One-time PIN login: https://developers.cloudflare.com/cloudflare-one/identity/one-time-pin/
- Cloudflare – Session management (thời gian phiên, Revoke): https://developers.cloudflare.com/cloudflare-one/identity/users/session-management
- Cloudflare Access – bảng giá (Free tới 50 người dùng): https://www.cloudflare.com/en-gb/products/zero-trust/access
- Chrome – Revisiting installability criteria (bỏ yêu cầu service worker khi cài từ menu, Chrome 108 điện thoại/112 máy tính): https://developer.chrome.com/blog/update-install-criteria
- WebKit – iOS/iPadOS 26: mọi trang thêm vào màn hình chính mở như web app: https://webkit.org/?p=16993
- Microsoft – Device Encryption in Windows (Home dùng được; BitLocker trên Pro/Enterprise/Education): https://support.microsoft.com/help/4502379
- Tailscale – Pricing FAQ (gói Personal chỉ cho mục đích phi thương mại): https://tailscale.com/kb/1251/pricing-faq
- MySQL Connector/J – `sslMode` mặc định PREFERRED: https://dev.mysql.com/doc/connector-j/en/connector-j-connp-props-security.html

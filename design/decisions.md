# Nhật ký quyết định

Mỗi mục ghi: lúc đó gặp chuyện gì → chọn cách nào → vì sao, đã bỏ cách nào. Dùng để trả lời câu "sao em không làm kiểu kia?".

> - D01–D23 chép từ dự án gốc `E:\DoAnTotNghiepWeb\docs\` (commit 88eeccc). Tên lớp, đường dẫn (`docs/…`, `static/…`, `app_user`) trong các mục đó là của **code cũ**;
>   tra tên mới ở `REFACTOR.md` mục 4.
> - D24–D26 (21/12/2026): góp ý của chủ quán sau buổi demo. D27–D37 (07–26/12/2026): chuyển nền tảng và đợt rà soát trước khi bảo vệ.
> - 23 quyết định kỹ thuật lúc chuyển sang bộ khung mới (R01–R23) nằm riêng ở `REFACTOR.md` mục 5.

## D01 — Một tài khoản đăng nhập chung + PIN chủ cho báo cáo  ⚠️ ĐÃ ĐƯỢC THAY THẾ BỞI D15 (29/11/2026)
> **Đã gỡ khỏi code ngày 01/12/2026** (bỏ `OwnerPinService`, `OwnerPinInterceptor`, `WebConfig`, khoá `OWNER_PIN_HASH`). Giữ mục này để giải thích lịch sử thiết kế. Thiết kế hiện hành: D15.
- **Bối cảnh:** PGNV ghi "một tài khoản chung"; KH yêu cầu bảo mật doanh thu; 3 người dùng chung 1 PC, bố mẹ lớn tuổi, đông khách không thể đăng xuất/đăng nhập liên tục.
- **Quyết định:** đăng nhập 1 lần, giữ phiên; mỗi đơn chọn người bán từ danh sách; màn hình báo cáo doanh thu/lợi nhuận yêu cầu PIN chủ, tự khoá sau vài phút.
- **Lý do:** vừa nhanh khi bán, vừa bảo vệ số liệu nhạy cảm.

## D02 — Triển khai trên cloud (VPS)
- **Bối cảnh:** cả 3 người đi giao hàng, cần xem tồn/tạo đơn trên điện thoại (GVHD cũng gợi ý); lo PC hỏng mất dữ liệu. Mạng tại quán ổn định.
- **Quyết định:** 1 VPS (~100–200k/tháng), Docker Compose, HTTPS. Web responsive thay vì app mobile riêng.
- **Rủi ro:** mất mạng → không bán trên hệ thống; phương án dự phòng: ghi sổ tạm, nhập lại sau.
- *(19/12/2026)* Đã làm sẵn thêm cách thứ hai: cài ngay trên máy ở quán, điện thoại vào qua Cloudflare Tunnel. So chi phí và ưu nhược ở `deploy/README.md`. Chờ chủ quán chọn.

## D03 — Backup: cloud là chính, sao lưu về PC quán (phương án A)
- **Lựa chọn khác đã loại:** B (local chính, cloud chỉ đọc – điện thoại không tạo đơn được); C (đồng bộ 2 chiều offline – xung đột tồn kho, quá phạm vi).
- **Quyết định:** mysqldump hằng đêm → lưu trên VPS/object storage + PC quán tự tải bản mới nhất. Demo khôi phục khi bảo vệ.

## D04 — Spring Boot + HTML/Bootstrap/JS thuần, 1 ứng dụng duy nhất  (phần frontend được nới ra ở D19)
- **Lý do:** đúng công nghệ PGNV (Java, HTML/CSS/JS, CSDL quan hệ); GVHD cho phép framework; ít thứ phải học, deploy 1 lần.

## D05 — Mẫu Excel kê khai: tạm dùng S1a-HKD
- **Bối cảnh:** KH làm theo mẫu hộ kinh doanh < 1 tỷ/năm nhưng chưa đưa mẫu.
- **Quyết định:** dùng mẫu S1a-HKD (Thông tư 152/2025/TT-BTC), thiết kế để dễ đổi bố cục khi có mẫu thực tế.
- **Kiểm lại 26/12/2026:** S1a-HKD là mẫu cho hộ không phải nộp thuế GTGT và TNCN. Ngưỡng này hiện là **1 tỷ đồng/năm** (Nghị định 141/2026/NĐ-CP ngày 29/4/2026, trước đó là 500 triệu), khớp với lời khách.
  Quán vượt 1 tỷ thì đổi sang mẫu S2a-HKD (chỉ sửa `ExcelExportService`) và phải dùng hoá đơn điện tử. Vẫn cần hỏi quán: mẫu đang dùng, doanh thu thật.
- **Đã làm (03/12/2026):** xem D20.

## D06 — Lợi nhuận gộp là tính năng mở rộng
- Có sẵn giá nhập nên tính đơn giản; giới thiệu với KH, bỏ nếu không cần.

## D07 — Đơn vị tính cố định cho mỗi sản phẩm
- Chưa rõ cách bán gạch (viên/thùng/m²). Mặc định 1 đơn vị/sản phẩm, không quy đổi; mở rộng sau nếu cần.

## D08 — Dữ liệu giả lập tách riêng
- Seed chỉ nạp với profile `demo`; production DB trống.

## D09 — Lưu đơn + trừ kho trong 1 transaction, khoá dòng sản phẩm
- `SELECT … FOR UPDATE` (khoá bi quan) các sản phẩm trong đơn, theo thứ tự id để tránh deadlock; kiểm tra tồn sau khi khoá.
- Lý do: 3 người (và điện thoại khi giao hàng) có thể bán cùng lúc → tránh bán quá món cuối cùng.
- Thiếu hàng → trả lỗi `INSUFFICIENT_STOCK` kèm danh sách; người bán có thể xác nhận "vẫn bán" (sổ sách lệch thực tế), khi đó tồn được phép âm và sẽ được sửa bằng kiểm kê.

## D10 — Sổ kho `stock_movement`
- Mọi biến động tồn (tồn đầu, bán, huỷ, nhập, kiểm kê) ghi 1 dòng với số thay đổi và tồn sau. Chỉ `StockLedger` được đổi tồn.
- Lý do: truy vết được vì sao tồn lệch, phục vụ kiểm kê và giải thích với chủ quán.

## D11 — Dòng đơn lưu bản chụp giá
- `sales_order_item` lưu tên, đơn vị, giá niêm yết, giá bán thực tế, giá nhập tại thời điểm bán → doanh thu, lợi nhuận gộp không đổi khi sửa giá sản phẩm sau này.

## D12 — Spring Boot 3.5 + Flyway, Hibernate không tự sửa bảng
- Tài liệu/hướng dẫn phổ biến nhất; schema viết tay bằng SQL (dễ đưa vào báo cáo, kiểm soát ràng buộc CHECK/FK), `ddl-auto: none`.
- Có thể nâng lên Spring Boot 4 sau nếu cần. → *(07/12/2026)* đã nâng, xem D27. Phần Flyway và "Hibernate không tự sửa bảng" giữ nguyên.

## D13 — Kiến trúc Modular Monolith (monolith chia module)
- **Bối cảnh:** đồng nghiệp gợi ý tổ chức kiểu microservice (repo `E:\thesis`: 4 project `auth`, `product`, `order`, `report` riêng).
- **Quyết định:** giữ **một ứng dụng** Spring Boot, chia module theo nghiệp vụ (`auth, catalog, seller, sales, inventory, report`).
- **Lý do:**
  - Lưu đơn + trừ kho phải nằm trong **một transaction** (D09). Tách order và kho ra 2 service thì phải dùng saga / bù trừ – rất khó.
  - Dùng chung một DB cho 2 service (Shared Database) thì làm được transaction, nhưng là anti-pattern: logic kho bị chép sang order, không rõ ai sở hữu bảng, không deploy độc lập được (“distributed monolith”).
  - Quy mô 3 người dùng, 1 người phát triển, thời gian ngắn → 1 ứng dụng = 1 lần chạy, 1 lần deploy.
- **Quy tắc để giữ đúng tinh thần “module”:** mỗi module sở hữu bảng của mình; module khác chỉ gọi qua **Service công khai** của nó, không gọi thẳng Repository của module khác.
- **Đã sửa (29/11/2026):** module khác không còn gọi Repository của module catalog / sales:
  - `CatalogService.lockProductsForUpdate`, `lowStockProducts`, `getSupplier` – "API nội bộ" cho module bán hàng và kho.
  - `OrderService.dailyRevenue` – "API nội bộ" cho module báo cáo.
  - Còn một ngoại lệ có chủ đích: `OrderService` dùng `SellerRepository` (chỉ đọc tên người bán). Module auth gọi module seller qua `SellerService` (đúng quy tắc).
  - 01/12/2026: module báo cáo chỉ gọi `OrderService` (`bestSellers`, `lastSoldAtByProduct`, `dailyCost`) và `CatalogService.activeProductsInStock` – không đụng Repository của module khác.
- **Câu trả lời phản biện:** “Với quy mô cửa hàng 3 người dùng, em chọn modular monolith: chia module theo nghiệp vụ như microservice nhưng triển khai thành một ứng dụng, giữ được nhất quán dữ liệu khi bán hàng (một transaction), giảm chi phí vận hành, và có thể tách thành microservice khi cần.”

## D14 — Maven Wrapper + chuẩn hoá xuống dòng (học từ repo `E:\thesis`)
- Thêm `app/mvnw`, `app/mvnw.cmd`, `app/.mvn/wrapper/maven-wrapper.properties`: chạy `.\mvnw.cmd ...` thay cho `mvn ...`, **không cần cài Maven**; lần đầu tự tải Maven 3.9.11 về `~/.m2/wrapper`.
  - Repo tham khảo dùng Maven 3.10.1; ở đây chọn 3.9.11 (bản ổn định đã dùng rộng rãi, đủ cho Spring Boot 3.5). Muốn đổi → sửa `distributionUrl`.
- Thêm `.gitattributes`: giữ `mvnw` luôn xuống dòng kiểu LF (nếu bị Windows đổi sang CRLF sẽ không chạy được trên Linux/VPS/Docker), `*.cmd` luôn CRLF.
- Mở rộng `.gitignore` theo mẫu chuẩn của Spring Initializr (IntelliJ, Eclipse, NetBeans, VS Code, `HELP.md`…).

## Ghi chú: đối chiếu với repo tham khảo `E:\thesis` (29/11/2026)
| Thứ trong repo tham khảo | Quyết định | Lý do |
|---|---|---|
| Maven Wrapper (`mvnw`) | ✅ Áp dụng (D14) | Không cần cài Maven, build giống nhau mọi máy |
| `.gitattributes`, `.gitignore` chuẩn | ✅ Áp dụng (D14) | Tránh lỗi xuống dòng, không commit rác của IDE |
| Chia theo nghiệp vụ (auth, product, order, report) | ✅ Đã có, ở mức **package** | Xem D13 |
| Thư mục `design/` riêng cho biểu đồ | ✅ Đã có: `docs/design/` | |
| 4 project / 4 service riêng | ❌ Không áp dụng | Xem D13 |
| Java 25, Spring Boot 4 | ❌ Lúc đó không áp dụng → ✅ từ 07/12/2026 (D27) | Máy dev có Java 22; Spring Boot 3.5 tài liệu phổ biến hơn (D12) |
| PostgreSQL | ❌ Không áp dụng | Phiếu giao nhiệm vụ ghi MySQL |
| OAuth2 / JWT resource server | ❌ Lúc đó không áp dụng → ✅ dùng JWT từ 07/12/2026 (D27) | Đã chốt D15: nhiều tài khoản nhưng vẫn dùng đăng nhập phiên (session) của Spring Security – đủ cho 1 ứng dụng web, không cần JWT |
| Đăng ký tài khoản, OTP qua SMS gateway | ❌ Không áp dụng | Tài khoản do ADMIN tạo (D15); SMS gateway tốn phí, phải đăng ký nhà mạng |
| Biến thể sản phẩm | ⏸ Tạm gác (D16) | Khách chưa yêu cầu |
| Cảnh báo “hàng đầy” | ❌ Bỏ (D17) | Không phải nhu cầu của quán |
| Nhập sản phẩm bằng Excel | ⏸ Đề xuất giai đoạn 2 | Hữu ích khi nhập liệu ban đầu cho quán (hàng trăm mặt hàng) – SV đề xuất |
| Tạo đơn → xác nhận đơn → huỷ | ✅ Áp dụng (D18) | Đúng ý SV, khớp tình huống khách đổi ý |

## D15 — Phân quyền ADMIN / CHỦ / NHÂN VIÊN + đổi người bằng PIN (thay thế D01) — chốt 29/11/2026
- **Bối cảnh:**
  - Đồng nghiệp gợi ý: SV là **admin**, chỉ lo tạo / khoá tài khoản cho khách; mọi nghiệp vụ (kho, bán hàng, thanh toán…) là của tài khoản khách. Khi quán có thêm người, khách báo SV tạo tài khoản mới.
  - Ràng buộc từ phỏng vấn: 3 người thay phiên dùng **1 PC chung** tại quán, đông khách thì **không thể đăng xuất / đăng nhập liên tục**; bố mẹ lớn tuổi; ai cũng đi giao hàng (dùng điện thoại).
- **Quyết định – 3 vai trò:**

  | Vai trò | Ai | Quyền |
  |---|---|---|
  | **ADMIN** | Sinh viên (người giữ mật khẩu DB / server) | Chỉ quản lý tài khoản: tạo, khoá, đặt lại mật khẩu / PIN. **Không** bán hàng, **không** sửa kho, **không** xem doanh thu trong ứng dụng |
  | **CHỦ (OWNER)** | **Bố, mẹ, chị con gái** (cả 3) | Toàn bộ nghiệp vụ + xem báo cáo doanh thu / lợi nhuận + huỷ đơn đã hoàn thành + kiểm kê |
  | **NHÂN VIÊN (STAFF)** | Người ngoài nếu quán thuê sau này | Bán hàng, nhập hàng, xem kho. **Không** xem doanh thu |

- **Quyết định – dùng chung 1 máy: “đổi người bằng PIN”** (giống phần mềm POS ở siêu thị / quán cà phê):
  - Máy ở quán **đăng nhập 1 lần cho cả ngày** (phiên của máy), không ai phải đăng xuất.
  - Góc màn hình luôn hiện **“Đang bán: <tên>”**. Đổi người = bấm tên mình → gõ **PIN 4 số** (~2 giây).
  - Trên **điện thoại**: mỗi người đăng nhập bằng tài khoản riêng (tên + mật khẩu), ghi nhớ 30 ngày.
- **Hệ quả:**
  - Đơn hàng **tự ghi người bán** = người đang đăng nhập / đang chọn → bỏ ô chọn người bán, số liệu đáng tin hơn.
  - Bảo mật doanh thu theo **vai trò** (chỉ CHỦ xem báo cáo) thay cho “PIN chủ mở khoá báo cáo” của D01. Từ giờ **“PIN” = mã 4 số để đổi người nhanh**, mỗi người một PIN.
  - Bảng `seller` (người bán) sẽ gộp vào bảng tài khoản `app_user` (thêm cột vai trò, PIN băm) → cần migration Flyway `V2`.
- **Ghi chú trung thực cho báo cáo:** người giữ mật khẩu DB (admin) về kỹ thuật vẫn đọc được dữ liệu; phân quyền chỉ có hiệu lực ở tầng ứng dụng, ở tầng DB dựa vào trách nhiệm bảo mật của admin (như mọi công ty có người giữ tài khoản quản trị CSDL).
- **Nguồn:** SV đề xuất (dựa trên gợi ý đồng nghiệp + ràng buộc phỏng vấn) → **cần xác nhận lại với quán khi demo**.
- **Tiến độ:** ✅ **đã làm xong ở backend ngày 01/12/2026** (trước buổi demo, vì lịch demo chưa có). Frontend cập nhật theo `docs/frontendInstruction.md` mục 7. Use Case và báo cáo vẽ theo D15.
- **Ghi chú cài đặt (01/12/2026) – để trả lời phản biện và bàn giao:**
  - **Giữ bảng `seller`, không gộp vào `app_user`** (khác dự kiến ở trên): thêm cột `app_user.seller_id` (UNIQUE, khoá ngoại) nối tài khoản ↔ người bán. Lý do: đơn cũ, dữ liệu mẫu V900/V901 và báo cáo theo người bán không phải sửa; nhân viên nghỉ việc chỉ bị **khoá** tài khoản, tên vẫn còn trên đơn cũ. Tạo tài khoản CHỦ / NHÂN VIÊN → tự tạo người bán cùng tên.
  - Migration `V2__roles_and_pin.sql`: thêm `display_name`, `role` (CHECK `ADMIN/OWNER/STAFF`), `pin_hash`, `active`, `seller_id`; tài khoản cũ thành ADMIN; xoá `OWNER_PIN_HASH`. Dữ liệu demo: `db/demo/V902__demo_users.sql` (5 tài khoản, sinh bằng `scripts/gen_demo_users.py`).
  - Mật khẩu và PIN đều **băm bcrypt** (`{bcrypt}…`), không lưu bản rõ. PIN 4–6 chữ số, bắt buộc với CHỦ / NHÂN VIÊN; ADMIN không có PIN nên **không đổi sang ADMIN bằng PIN được**.
  - Đổi người: `POST /api/session/switch` kiểm PIN rồi thay "người đang đăng nhập" trong phiên (SecurityContext). Sai 5 lần → khoá đổi người 5 phút **theo phiên** (cấu hình `app.pin`).
  - Phân quyền đặt **một chỗ** trong `SecurityConfig` theo URL + method (dễ đọc, dễ đối chiếu bảng quyền). Lỗi quyền trả JSON `403 FORBIDDEN`.
  - **Nhân viên vẫn thấy giá nhập** (`costPrice`) vì họ làm nhập hàng (phải nhập giá). Cái được bảo vệ là **tổng hợp** doanh thu / lợi nhuận (báo cáo). Nếu quán muốn giấu cả giá nhập → làm sau (ẩn trường theo vai trò).
  - Cookie "ghi nhớ đăng nhập" thuộc người đăng nhập bằng mật khẩu: khi phiên hết hạn, máy quay về người đó (không phải người được đổi sang cuối cùng).
  - ADMIN đổi vai trò / khoá một người đang dùng → có hiệu lực ở **lần đăng nhập / đổi người kế tiếp** của người đó (phiên đang mở giữ thông tin cũ). Chấp nhận được với quy mô quán; ghi vào phần "hạn chế" của báo cáo.
  - Chỉ đổi vai trò OWNER ↔ STAFF; không tự khoá mình; không khoá ADMIN cuối cùng (tránh mất quyền quản trị).
  - Tương thích tạm cho giao diện cũ (`sellerId` trong đơn, `/api/me.ownerUnlocked`, `/api/owner/unlock|lock`, `Api.withOwnerPin`) – **đã xoá ngày 03/12/2026** sau khi frontend cập nhật xong.
- *(26/12/2026)* Ba vai trò và cách đổi người bằng PIN **giữ nguyên**. Cách cài đặt thì đã khác: bảng `app_user` thành `account`, đăng nhập bằng SĐT + JWT (D27),
  đếm PIN sai theo người bị thử (D30), khoá tài khoản có hiệu lực ngay (D22, D31). Mô tả đúng hiện nay: `NGHIEP_VU.md` mục 6.1–6.3.

## D16 — Tạm gác “biến thể sản phẩm” — chốt 29/11/2026
- **Bối cảnh:** Use Case tham khảo (từ đồng nghiệp, công ty product) có “quản lý biến thể” – ví dụ áo cùng mẫu khác màu.
- Ở cửa hàng này biến thể có thể là: gạch cùng mẫu khác kích thước (60x60 / 80x80), vòi khác màu, điều hoà khác công suất.
- **Quyết định:** chưa làm. **Mỗi biến thể = một sản phẩm riêng** (mã, giá, tồn kho riêng), ví dụ “Gạch Viglacera 60x60” và “Gạch Viglacera 80x80”.
- **Lý do:** khách chưa yêu cầu; thêm bảng biến thể kéo theo sửa đơn hàng, kho, báo cáo. Ghi vào mục “chưa xác nhận”, hỏi quán có cần gom nhóm mẫu không.

## D17 — Phạm vi Kho: bỏ “hàng đầy”, “nhập hàng” thuộc module Kho — chốt 29/11/2026
- **Bỏ** cảnh báo “hàng đầy / sắp đầy”: không phải nhu cầu của quán (do Use Case tham khảo tự thêm từ công ty khác). Chỉ giữ **sắp hết** và **hết hàng** như phỏng vấn.
- **Nhập hàng** đặt trong module **inventory**: tạo phiếu nhập (chọn nhà phân phối, sản phẩm, số lượng, giá nhập) → <<include>> cộng tồn kho + cập nhật giá nhập; xem lịch sử nhập hàng. (Code `InventoryService.createReceipt` đã có.)
- **Nhà phân phối** quản lý trong module **product/catalog**, cạnh danh mục.
- Use case module Kho: nhập hàng · lịch sử nhập · xem tồn kho · cảnh báo sắp hết / hết · kiểm kê (điều chỉnh tồn) · điều chỉnh ngưỡng sắp hết · xem sổ kho (lịch sử biến động).

## D18 — Luồng đơn hàng: nháp → xác nhận (kèm thanh toán) → hoàn thành / huỷ — chốt 29/11/2026
- **Ý của SV:** “Xác nhận đơn” là bước sau khi tạo đơn, để chắc chắn khách đã mua; phòng trường hợp đang tạo đơn, điền hết thông tin mà khách vội bỏ đi → có nút **huỷ đơn**.
- **Luồng:**
  ```
  Tạo đơn (NHÁP) ──► Xác nhận đơn ──► HOÀN THÀNH ──► (CHỦ) Huỷ đơn đã hoàn thành → hoàn kho
        │                 │
        └─ Huỷ nháp       └─ <<include>> kiểm tra tồn → THANH TOÁN → trừ kho (1 transaction, D09)
           (không đụng kho)
  ```
- **Vị trí các chức năng (bổ sung phần Use Case tham khảo bị thiếu):**
  - **Khi tạo đơn:** thêm / sửa / xoá món; thêm món là thấy ngay **tồn kho hiện có** (chống tình huống khách chờ rồi mới biết hết hàng); sửa giá / giảm giá cho khách quen.
  - **Khi xác nhận đơn** <<include>> **Thanh toán**: chọn tiền mặt / chuyển khoản, nhập số tiền khách trả → hệ thống tự xác định *trả đủ* / *đặt cọc – trả một phần* / *nợ*. **Người bán** tự ghi theo người đang đăng nhập (D15).
  - **Khi tra cứu đơn:** use case **“Thu nợ / thu tiền còn lại”** cho đơn còn nợ; bộ lọc “đơn còn nợ”.
- **Cài đặt (đơn giản để kịp demo):** đơn **nháp chỉ nằm trên màn hình** (giỏ hàng trong trình duyệt). Bấm “Xác nhận” mới gọi `POST /api/orders` → lưu DB + trừ kho; “Huỷ” = xoá giỏ. Không cần đổi CSDL. Nếu sau này cần **lưu nháp** (khách hẹn quay lại) → thêm trạng thái `DRAFT` bằng migration mới.
- Huỷ đơn **đã hoàn thành** (hoàn kho) chỉ CHỦ được làm (code `OrderService.cancel` đã có).

## D19 — Frontend tự chọn công nghệ, responsive bắt buộc — chốt 29/11/2026
- **Bối cảnh:** frontend do người khác làm; phiếu giao nhiệm vụ ghi HTML/CSS/JS là “nền tảng”, không cấm framework (GVHD đã đồng ý dùng framework phổ biến).
- **Quyết định:** người làm frontend **tự chọn** framework / thư viện (React, Vue, Bootstrap, Tailwind…). Backend giữ nguyên REST API.
- **Ràng buộc giữ nguyên** (để không phải sửa backend): cùng địa chỉ với backend (dev dùng proxy), gửi CSRF token, đăng nhập bằng form + cookie phiên, **build ra file tĩnh chép vào `app/src/main/resources/static`** → vẫn 1 ứng dụng, 1 lần deploy.
- **Responsive bắt buộc** (N03): dùng trọn luồng chính ở màn hình 360 px; tiêu chí chi tiết: `docs/frontendInstruction.md` mục 6A.
- **Câu trả lời phản biện:** “Em phát triển thêm giao diện bằng <framework>; nhờ tách REST API, giao diện thay được mà không ảnh hưởng nghiệp vụ.”

## D20 — Cách xuất sổ doanh thu Excel mẫu S1a-HKD (F16) — chốt 03/12/2026
- **Bối cảnh:** KH cần xuất Excel (phỏng vấn câu 23), chưa đưa mẫu cụ thể → dùng S1a-HKD (D05). Đã đối chiếu bố cục với **mẫu chính thức đăng Công báo số 51 ngày 23/01/2026** (Thông tư 152/2025/TT-BTC, hiệu lực 01/01/2026, thay TT 88/2021): phần đầu (hộ kinh doanh, địa chỉ, mã số thuế, số hiệu mẫu), tên sổ, địa điểm kinh doanh, kỳ kê khai, đơn vị tính, bảng 3 cột **Ngày tháng (A) / Diễn giải (B) / Số tiền (1)**, dòng **Tổng cộng**, ngày lập + chữ ký người đại diện.
- **Quyết định:**
  - **Mỗi ngày một dòng** (hướng dẫn của mẫu cho phép ghi "theo từng nghiệp vụ hoặc theo định kỳ"): diễn giải "Bán hàng hóa ngày dd/MM/yyyy (N đơn)", số tiền = tổng các đơn **hoàn thành** trong ngày (đơn huỷ không tính; đơn còn nợ vẫn tính vì là doanh thu bán hàng). Ngày không bán thì không có dòng.
  - Số liệu lấy từ **cùng hàm** báo cáo doanh thu theo ngày (`ReportService.revenue`) → sổ Excel luôn khớp số trên màn hình.
  - Thông tin hộ kinh doanh đặt bằng **cấu hình** (`app.shop.*`, biến môi trường `APP_SHOP_*`) thay vì màn hình nhập: thông tin này gần như không đổi, đỡ phải làm thêm giao diện. Trống → in dòng chấm để ghi tay.
  - File chỉ là **bản in / bản đối chiếu**; ô ngày là kiểu ngày, ô tiền là số (#,##0) nên mở bằng Excel vẫn lọc, cộng được.
  - API: `GET /api/reports/revenue/export?from=&to=` – chỉ CHỦ (như mọi báo cáo). Code: `report/ExcelExportService` (Apache POI).
- **Nguồn:** KH (cần Excel) + SV (chọn mẫu, cách ghi theo ngày) → **xác nhận lại với quán** khi dùng thử; đổi sang mẫu khác chỉ cần sửa `ExcelExportService`.

## D21 — Tra đơn theo sản phẩm (F18) — chốt 03/12/2026
- **Bối cảnh:** PGNV có "tra đơn theo sản phẩm"; tình huống thật: khách hỏi "lần trước mua bình nóng lạnh ngày nào, giá bao nhiêu", hoặc cần xem một mã hàng bán cho ai.
- **Quyết định:** không làm màn hình riêng; thêm tham số `productId` vào API lịch sử đơn `GET /api/orders` (lọc đơn **có ít nhất một dòng** là sản phẩm đó, dùng `exists` để mỗi đơn chỉ hiện 1 lần) và ô **Sản phẩm** (gợi ý) ở trang Đơn hàng.
- **Lý do:** dùng lại bộ lọc ngày / người bán / còn nợ sẵn có, ít code, người dùng không phải học thêm màn hình.

## D22 — Xử lý lỗi tập trung, kiểm tra dữ liệu chặt, khoá dòng khi sửa tiền — chốt 05/12/2026
- **Bối cảnh:** tester thử kịch bản xấu: gõ chữ vào ô số bị âm thầm thành 0 đ / 15 đ; số quá lớn báo "dữ liệu trùng"; lỗi bất ngờ chỉ hiện "Lỗi 500", không ai biết; huỷ đơn 2 lần hoàn kho 2 lần; nhân viên giảm được tiền khách đã trả; khoá tài khoản nhưng người đó vẫn dùng tiếp. Danh sách đầy đủ: `docs/review/kich-ban-xau.md`.
- **Quyết định:**
  - **Một chỗ xử lý mọi lỗi** (`common/GlobalExceptionHandler`): mọi lỗi đều trả JSON `{code, message, details}` tiếng Việt, có tên trường tiếng Việt (`common/FieldLabels`, "Dòng 1 – Số lượng"). Lỗi bất ngờ: **ứng dụng không sập**, chỉ yêu cầu đó thất bại, transaction rollback; trả 500 `INTERNAL_ERROR` kèm **mã lỗi ngắn `E-XXXXXX`**, không lộ chi tiết kỹ thuật.
  - **Nhật ký lỗi cho quản trị viên**: lỗi bất ngờ ghi vào bảng `error_log` (migration V3) – thời gian, người dùng, chức năng, loại lỗi, vết lỗi; ghi bằng transaction riêng (`REQUIRES_NEW`) để không bị rollback cùng nghiệp vụ; nếu ghi thất bại vẫn trả mã và ghi ra file log. ADMIN xem ở trang Quản trị → "Nhật ký lỗi hệ thống", bấm "Đã xử lý". Người dùng báo mã cho quản trị viên → tra đúng lỗi. Chưa gửi thông báo tức thì (Telegram/email) – để lúc triển khai cloud.
  - **Giới hạn giá trị** (`common/Limits`): tiền là số nguyên ≤ 10 tỷ; số lượng ≤ 1.000.000, tối đa 2 chữ số lẻ (khớp cột `DECIMAL(12,2)` – không để CSDL tự làm tròn); tổng một đơn/phiếu ≤ 1.000 tỷ; tồn ≤ 1 tỷ; tra cứu tối đa 366 ngày; đơn tối đa 200 dòng. Kiểm tra ở **cả hai phía**: frontend chặn gõ chữ + báo dưới ô (`Ui.checkMoney / checkQty`), backend `@Digits / @DecimalMax / @Pattern` (không tin frontend).
  - **Khoá dòng đơn** (`SELECT … FOR UPDATE`) khi huỷ đơn và thu nợ → không hoàn kho 2 lần, không ghi đè tiền.
  - **Chỉ CHỦ được giảm số tiền đã trả** (sửa khi ghi nhầm); NHÂN VIÊN chỉ thu thêm → không xoá được tiền đã thu.
  - **Làm mới tài khoản mỗi yêu cầu** (`auth/SessionUserRefreshFilter`): bị khoá → đăng xuất ngay (cả cookie "ghi nhớ"); đổi vai trò → có hiệu lực ngay. Đổi lại: thêm 1 truy vấn nhỏ theo khoá chính mỗi yêu cầu – không đáng kể với quán nhỏ.
  - **Giờ Việt Nam cố định** (`TimeZone.setDefault("Asia/Ho_Chi_Minh")` trong `QlbhApplication`): máy chủ cloud để UTC thì đơn buổi sáng vẫn vào đúng ngày.
- **Lý do:** dữ liệu tiền/kho sai là lỗi nặng nhất của hệ thống bán hàng; xử lý tập trung giúp thêm API mới tự được bảo vệ, không phải nhớ bắt lỗi từng chỗ.

## D23 — Quy tắc "xoá" danh mục khi đang được dùng — chốt 05/12/2026
- **Bối cảnh:** tester hỏi "xoá nhà phân phối thì sản phẩm liên quan thế nào?". Trước đây ẩn NPP xong, mở sửa sản phẩm thì ô NPP trống → bấm Lưu là **mất NPP** khỏi sản phẩm; ẩn nhóm hàng còn sản phẩm thì sản phẩm "lạc nhóm"; ẩn nhầm không khôi phục được.
- **Quyết định** (vẫn là xoá mềm – không bao giờ xoá thật vì đơn cũ, sổ kho cần giữ):
  - **Nhà phân phối**: cho ẩn ("ngừng hợp tác") dù còn sản phẩm. Sản phẩm **giữ nguyên** NPP cũ (hiện kèm "(ngừng hợp tác)") và vẫn bán bình thường. Không chọn được NPP đã ẩn cho sản phẩm khác hoặc phiếu nhập mới (`SUPPLIER_INACTIVE`); sửa sản phẩm mà **giữ nguyên** NPP cũ thì được. Trả về số sản phẩm còn gắn để giao diện thông báo.
  - **Nhóm hàng**: **không** cho ẩn khi còn sản phẩm đang kinh doanh (`CATEGORY_IN_USE`) – vì nhóm bắt buộc và dùng để lọc. Chuyển sản phẩm sang nhóm khác hoặc ngừng kinh doanh chúng trước.
  - **Sản phẩm**: ngừng kinh doanh thì không bán / nhập được nữa (`PRODUCT_INACTIVE`), đơn cũ giữ tên + giá chụp sẵn (D11).
  - **Khôi phục**: CHỦ bật "Hiện cả mục đã ẩn" → nút Khôi phục (`POST /api/{categories|suppliers|products}/{id}/restore`). Kinh doanh lại sản phẩm cần nhóm của nó đang hoạt động.
  - **Trùng tên/mã** báo rõ đang trùng với mục nào (`CATEGORY_NAME_TAKEN`, `SUPPLIER_NAME_TAKEN`, `PRODUCT_CODE_TAKEN`).
- **Lý do:** NPP ngừng hợp tác là chuyện thường (hàng tồn vẫn phải bán hết); nhóm hàng thì không nên có sản phẩm "mồ côi".

## D24 — Ảnh sản phẩm: bảng MỚI `product_image` trong MySQL — chốt 21/12/2026
- **Bối cảnh:** sau buổi demo, chủ cửa hàng muốn thêm ảnh sản phẩm để cho khách xem kiểu dáng trước khi vào kho lấy hàng; ảnh **không bắt buộc**.
  SV lo sửa CSDL đang chạy thật là rủi ro.
- **Đã cân nhắc:** (a) thêm cột vào bảng `product` – phải `ALTER` bảng đang dùng, mọi câu đọc sản phẩm kéo theo ảnh; (b) lưu file trên ổ đĩa + đường dẫn
  trong CSDL – thêm 1 thư mục phải sao lưu riêng, quyền file, volume Docker; (c) dịch vụ lưu trữ riêng (MinIO/S3) – thêm 1 phần mềm phải chạy và bảo vệ;
  (d) **bảng mới** chỉ chứa ảnh. Chủ đề tài chọn (d) ("Bảng mới trong MySQL").
- **Quyết định:**
  - Migration **V0005 chỉ TẠO bảng mới** `product_image(product_id PK+FK, content_type, size_bytes, data MEDIUMBLOB, updated_at)`; không sửa V0001–V0004,
    không đổi bảng `product`. Mỗi sản phẩm tối đa **1 ảnh** (khoá chính = `product_id`).
  - Chỉ nhận **JPG, PNG, WEBP**, nhận dạng bằng **chữ ký đầu file** (không tin tên file / Content-Type trình duyệt gửi); **không nhận SVG** (có thể chứa
    JavaScript). Tối đa **1 MB**; trình duyệt thu nhỏ trước khi gửi (cạnh dài ≤ 1280 px, JPEG). CSDL chặn thêm lần nữa bằng `CHECK`.
  - API: `GET|POST|DELETE /api/products/{id}/image`. Danh sách / chi tiết sản phẩm có thêm `imageVersion` (thời điểm cập nhật ảnh, null = chưa có),
    lấy bằng 1 câu truy vấn nhẹ **không đọc dữ liệu ảnh**. Đường dẫn ảnh kèm `?v=imageVersion` nên trình duyệt được giữ ảnh tạm 1 năm
    (`Cache-Control: private`) mà không bao giờ hiện ảnh cũ.
  - Quyền: thêm / đổi / xoá ảnh = **CHỦ** (luật sẵn có `POST/DELETE /api/products/**` → OWNER, không sửa `SecurityConfig`); xem ảnh = CHỦ + NHÂN VIÊN.
    Không có đường dẫn ảnh công khai (ảnh tải bằng `fetch` kèm token rồi tạo đường dẫn tạm `blob:`).
- **Đổi lại:** CSDL và bản sao lưu lớn thêm khoảng 0,2–0,4 MB mỗi ảnh (500 ảnh ≈ 100–200 MB); script sao lưu thêm `--hex-blob`.
- **Lý do:** rủi ro thấp nhất với CSDL đang chạy thật; ảnh nằm cùng dữ liệu nên sao lưu / khôi phục một chỗ; đủ cho quy mô vài trăm sản phẩm.

## D25 — In hoá đơn bán hàng từ trình duyệt; thông tin cửa hàng lấy từ cấu hình — chốt 21/12/2026
- **Bối cảnh:** chủ cửa hàng muốn tạo đơn xong có nút in hoá đơn ngay; chưa rõ máy in (giấy A4 hay máy in hoá đơn nhỏ). Hoá đơn giấy cửa hàng đang
  dùng có 2 khổ (A4 và khổ nhỏ hơn), nội dung giống nhau: tên cửa hàng, dòng ngành hàng, ĐC, ĐT; "HÓA ĐƠN BÁN HÀNG"; Tên khách hàng, Địa chỉ; bảng
  STT | Tên hàng | Số lượng | Đơn giá | Thành tiền; Tổng cộng; Bằng chữ; Ngày … tháng … năm; chữ ký Khách hàng / Chủ cửa hàng.
- **Quyết định:**
  - Trang **`invoice.html`** dựng hoá đơn theo đúng bố cục trên bằng HTML/CSS và in bằng hộp thoại in của trình duyệt (`window.print()`): không thư viện
    PDF, không cài phần mềm in riêng. Mở từ nút "In hóa đơn" ở dải báo lưu đơn (trang Bán hàng) và ở chi tiết đơn (trang Đơn hàng, đơn chưa huỷ).
  - Khổ giấy: **A4, A5 dọc / ngang, giấy cuộn 80 mm / 58 mm**, hoặc tự nhập rộng × cao (mm); cỡ chữ 80–130 %; lựa chọn nhớ trên máy. Khổ tờ tự kẻ thêm
    dòng trống cho đủ trang (giống mẫu giấy); hơi tràn thì tự giảm cỡ chữ tối đa 25 %; đơn dài in nhiều trang, dòng tiêu đề bảng lặp lại.
    `@page { margin: 0 }` (lề nằm trong tờ) nên trình duyệt không in thêm đầu / chân trang.
  - Phần đầu hoá đơn: biến môi trường `APP_SHOP_NAME`, `APP_SHOP_DESCRIPTION` (nhiều dòng ngăn bằng `|`), `APP_SHOP_ADDRESS`, `APP_SHOP_PHONE`, đọc qua
    `GET /api/shop` (CHỦ + NV). **Không** thêm bảng cài đặt vào CSDL (như D20). Để trống → in dòng chấm để ghi tay.
  - Địa chỉ khách: đơn hàng **không** có cột địa chỉ. Chủ đề tài chọn "dòng chấm + gõ tạm khi in": gõ ở thanh công cụ của trang in, chỉ để in,
    **không lưu** (tên / SĐT khách lấy sẵn từ đơn và cũng sửa tạm được khi in).
  - Đơn đã huỷ vẫn in được nhưng có chữ "ĐÃ HUỶ" mờ giữa tờ; tiền bằng chữ dùng hàm `Ui.moneyToWords` (D26).
- **Giới hạn:** đây là **hoá đơn bán hàng nội bộ** giống mẫu giấy quán đang dùng, **không** phải hoá đơn điện tử theo quy định thuế; nếu quán thuộc diện
  phải dùng hoá đơn điện tử thì vẫn lập riêng. Phần mềm không tự tạo file PDF (PV-23 vẫn giữ: báo cáo chỉ xuất Excel); người dùng muốn PDF thì chọn
  "Lưu thành PDF" trong hộp thoại in của trình duyệt.

## D26 — Che giá nhập trên màn hình; ô tiền tự chấm hàng nghìn + dòng "bằng chữ" — chốt 21/12/2026
- **Bối cảnh (góp ý của chủ cửa hàng):** (1) ở trang Sản phẩm, giá nhập phải được ẩn, có nút để hiện, vì khách đứng cạnh có thể nhìn thấy; giá bán vẫn hiện.
  (2) ô nhập tiền: gõ 80000 thì ngay trong ô phải thành 80.000, và dòng chữ nhỏ bên dưới ghi số tiền **bằng chữ** thay cho "80.000 đ".
- **Quyết định:**
  - Bảng sản phẩm: cột Giá nhập hiện `••••••`; nút "Hiện" ở tiêu đề cột mở cả cột, **tự che lại sau 30 giây** và khi chuyển sang thẻ / ứng dụng khác.
    Form sửa sản phẩm: ô giá nhập và dòng chữ của nó bị làm nhoè; bấm vào ô (để sửa) hoặc bấm "Hiện" thì rõ. Thêm sản phẩm mới thì không che.
    Đây là **che trên màn hình** chống nhìn trộm, **không** đổi phân quyền (NV vẫn không thấy cột này như trước – D15).
  - *(26/12/2026)* Thêm cách xem **từng món**: bấm vào ô `••••••` của một dòng thì chỉ dòng đó hiện giá nhập, bấm sang dòng khác thì dòng trước tự che.
    Lý do: lúc cần xem giá nhập thường là lúc khách đang đứng cạnh hỏi bớt giá; mở cả cột thì khách thấy luôn giá nhập của mọi món khác.
    Vẫn giữ nút mở cả cột (đổi tên "Hiện hết") cho lúc vắng khách, cần so nhiều món. Cả hai cách tự che sau 30 giây.
  - Ô tiền: thẻ `<input>` có thuộc tính `data-money` được `ui.js` định dạng ngay khi gõ, giữ đúng vị trí con trỏ; Backspace ngay sau dấu chấm xoá luôn
    chữ số trước nó. Áp dụng: giá bán, giá nhập (form sản phẩm, phiếu nhập), đơn giá trong giỏ, giảm giá, khách trả, thu nợ.
  - Đọc số thành chữ theo cách đọc tiền thông dụng: "linh" (105 = một trăm linh năm), "mốt / tư / lăm", nhóm sau đọc đủ "không trăm"
    (1.050.000 = một triệu không trăm năm mươi nghìn), bỏ nhóm toàn số 0, tỷ trở lên đọc phần tỷ trước; kết thúc bằng "đồng".
  - Backend **không đổi**: vẫn kiểm tra số như cũ (`checkMoney` ở giao diện chấp nhận "80.000"; JSON gửi đi vẫn là số).

## D27 — Chuyển sang Spring Boot 4, Java 25, đăng nhập bằng JWT; giữ MySQL — chốt 07/12/2026
- **Bối cảnh:** bản đầu chạy tốt trên Spring Boot 3.5. Có bộ khung `E:\thesis` mới hơn: Spring Boot 4.0, Java 25, đăng nhập bằng JWT, thư mục chia theo tầng.
- **Quyết định:** chuyển code sang bộ khung này. **Nghiệp vụ giữ nguyên 100%**, chỉ đổi những gì bộ khung bắt buộc: SĐT thay tên đăng nhập, JWT thay phiên, dạng JSON báo lỗi.
  Riêng database **giữ MySQL** chứ không theo PostgreSQL của bộ khung, vì phiếu giao nhiệm vụ ghi MySQL và máy đang dùng MySQL.
- **Vì sao JWT hợp hơn phiên?** Điện thoại và máy tính cùng dùng một bộ API; máy chủ không phải nhớ từng người đang đăng nhập. Nhược điểm của JWT là khó thu hồi, đã xử lý ở D31.
- **Đổi lại:** phải viết lại phần đăng nhập, phân quyền và các test của phần đó. Chi tiết từng thay đổi: R01–R23 trong `REFACTOR.md`.

## D28 — Mỗi giỏ hàng, mỗi phiếu nhập có một mã riêng để không lưu trùng — chốt 25/12/2026
- **Bối cảnh:** cắt mạng đúng lúc bấm Lưu: máy chủ đã lưu xong nhưng điện thoại không biết. Người bán bấm lại là ra **hai đơn**, kho trừ hai lần. Phiếu nhập cũng vậy.
- **Quyết định:** trình duyệt sinh một mã ngẫu nhiên cho mỗi giỏ, bấm lưu bao nhiêu lần cũng gửi mã đó. Máy chủ thấy mã đã có thì trả lại đơn cũ. Cột mã đặt UNIQUE để hai yêu cầu
  tới cùng một lúc cũng chỉ lọt một.
- **Đã cân nhắc:**
  - Khoá nút Lưu trong lúc gửi: vẫn giữ, nhưng không đủ, vì mất mạng thì nút lại mở ra.
  - Chặn hai đơn giống nhau trong vòng một phút: sai, vì hai khách khác nhau có thể mua y hệt nhau.
- **Trường hợp khó:** lần đầu đã lưu, người bán sửa giỏ rồi mới bấm lại. Máy không đoán, nó hỏi người bán đây là đơn khác hay muốn xem lại đơn cũ.

## D29 — Gửi kèm số cũ đang thấy trên màn hình — chốt 25/12/2026
- **Bối cảnh:** Bố và Mẹ cùng mở một đơn "đã trả 200.000". Bố thu 300.000. Màn hình của Mẹ vẫn là số cũ, Mẹ thu 400.000 thì ghi đè, sổ thiếu 300.000. Khoá dòng (D09, D22) không chặn được
  vì hai người bấm cách nhau vài phút.
- **Quyết định:** thu nợ, kiểm kê, sửa giá sản phẩm đều gửi kèm con số người dùng đang nhìn thấy. Khác số trong database thì từ chối, tải lại số mới cho người dùng xem.
- **Đã cân nhắc:** thêm cột `version` cho mỗi bảng (`@Version` của JPA). Làm vậy thì **bất kỳ** thay đổi nào cũng bị từ chối: đang mở form sửa giá mà có người bán một cái ấm là phải làm lại từ đầu.
  So đúng con số liên quan thì chỉ từ chối khi thật sự có vấn đề, và câu báo nói được cụ thể "giá nhập vừa đổi".

## D30 — Giới hạn số lần gõ sai mật khẩu và PIN — chốt 25/12/2026
- **Bối cảnh:** đăng nhập sai bao nhiêu lần cũng được. PIN thì có đếm nhưng đếm theo cookie, xoá cookie là được thử lại từ đầu.
- **Quyết định:** sai 5 lần thì khoá 5 phút, tiếp nữa là 15 phút, 1 giờ, 24 giờ. PIN đếm theo **người bị dò**. Mật khẩu đếm theo **SĐT + máy đang gõ**, cộng thêm hai mức chung cho một máy và cho một SĐT.
- **Vì sao mật khẩu không đếm chỉ theo SĐT?** Vì kẻ xấu cố tình gõ sai vài lần là chủ quán cũng bị khoá ngoài. Đếm theo cặp thì chủ quán vẫn vào được từ máy của mình.
- **Vì sao không dùng hình ảnh xác nhận (captcha)?** Phải gọi dịch vụ bên ngoài, và bố mẹ lớn tuổi khó dùng.
- **Đổi lại:** bộ đếm nằm trong bộ nhớ, khởi động lại app là đếm lại từ đầu. Chấp nhận được vì người dò không tự khởi động lại máy chủ được.

## D31 — Mật khẩu từ 8 ký tự; đổi mật khẩu thì mọi máy khác bị thoát — chốt 25/12/2026
- **Bối cảnh:** mật khẩu 6 ký tự, `123456` cũng nhận. Đổi mật khẩu xong thì máy đã đăng nhập từ trước vẫn dùng tiếp được 7 ngày.
- **Quyết định:**
  - Ít nhất 8 ký tự, từ chối loại dễ đoán. Không bắt phải có chữ hoa, ký tự đặc biệt, vì bắt vậy thì người ta đặt `Matkhau@1` rồi dán giấy lên màn hình. Câu báo lỗi gợi ý ghép vài từ dễ nhớ.
  - Mỗi tài khoản có số `session_version`, ghi cả vào JWT. Đổi mật khẩu, đổi PIN, bị khoá thì số này tăng, mọi vé cũ hỏng ngay.
  - Dùng liên tục cũng phải đăng nhập lại sau tối đa 30 ngày.
- **Đã cân nhắc:** lưu danh sách mọi vé đang dùng để xoá từng cái. Phải thêm bảng và nhớ dọn; một con số cho mỗi tài khoản là đủ.
- **Đổi lại:** thêm một câu đọc database theo khoá chính ở mỗi lần gọi (đã có sẵn từ D22).

## D32 — Nhật ký thao tác — chốt 25/12/2026
- **Bối cảnh:** sửa giảm số khách đã trả, huỷ đơn, đổi giá, kiểm kê đều không để lại tên người làm. Thiếu tiền thì không biết hỏi ai.
- **Quyết định:** bảng `activity_log` ghi ai, lúc nào, đổi từ bao nhiêu thành bao nhiêu. Chỉ thêm, không có chức năng sửa hay xoá. Chủ xem hết, ADMIN chỉ xem phần tài khoản.
  Ghi trong cùng transaction với việc chính, nên không có chuyện nhật ký nói "đã thu tiền" mà đơn thì chưa.
- **Bán hàng không ghi vào đây**, vì đơn đã có sẵn người bán và giờ bán. Ghi thêm thì nhật ký dài, tìm chỗ sửa tiền rất khó.
- **Đã cân nhắc:** dùng thư viện tự ghi mọi thay đổi của mọi bảng (Hibernate Envers). Đầy đủ hơn nhưng sinh ra một bảng phụ cho mỗi bảng, và chủ quán đọc không hiểu.

## D33 — Thư viện giao diện đặt sẵn trong dự án, thêm CSP — chốt 25/12/2026
- **Bối cảnh:** Bootstrap, biểu tượng, biểu đồ, phông chữ tải từ trang khác trên mạng. Trang đó bị người ta sửa file là mã độc chạy ngay trong app. Quán mất mạng thì giao diện vỡ.
- **Quyết định:** chép đúng phiên bản đang dùng vào `frontend/assets/vendor/`, ghi kèm mã SHA-256 để đối chiếu. Thêm header CSP: trình duyệt chỉ chạy file `.js` của app. Bỏ hết `onclick="…"` viết trong trang.
- **Đã cân nhắc:** vẫn tải từ ngoài nhưng thêm mã kiểm tra (SRI). Chặn được file bị sửa, nhưng mất mạng thì vẫn vỡ giao diện.
- **Đổi lại:** muốn nâng phiên bản thư viện thì phải tự tải về (hướng dẫn ở `frontend/assets/vendor/README.md`).

## D34 — Database tự giữ luật về tiền — chốt 25/12/2026
- **Bối cảnh:** luật "đã trả không vượt tổng đơn" chỉ có trong code Java. Code sửa sai, hoặc có người sửa thẳng trong MySQL, thì số sai vào thẳng sổ.
- **Quyết định:** thêm ràng buộc CHECK (V0008): tổng = tiền hàng − giảm giá; đã trả ≤ tổng; tình trạng thanh toán khớp với số tiền; thành tiền = giá × số lượng; sổ kho không có dòng 0.
- **Vì sao không viết trigger tự sửa?** Trigger chạy ngầm, đọc code Java không thấy nó. CHECK thì chỉ có một việc: sai là từ chối.
- **Đã thử:** 5 câu UPDATE cố tình sai đều bị MySQL từ chối, toàn bộ đơn demo và đơn cũ đều qua.

## D35 — Tìm hàng không phân biệt dấu, cả "đ" và "d" — chốt 25/12/2026
- **Bối cảnh:** gõ không dấu cho nhanh: "den led", "dieu hoa" ra 0 sản phẩm, vì bảng mã cũ coi "đ" và "d" là hai chữ khác hẳn.
- **Quyết định:** đổi bảng so sánh chữ của hai cột tên và mã sản phẩm sang `utf8mb4_0900_ai_ci` (có sẵn trong MySQL 8).
- **Đã cân nhắc:** thêm một cột tên không dấu. Phải nhớ sửa cả hai cột mỗi khi đổi tên. Máy tìm kiếm riêng (Elasticsearch) thì quá thừa cho vài trăm sản phẩm.
- **Đổi lại:** "ma" và "mã" ra cùng kết quả. Với danh sách vài trăm món thì ra dư vài dòng vẫn hơn là không ra.

## D36 — Ô "Khách trả" không được để trống — chốt 25/12/2026
- **Bối cảnh:** để trống thì trước đây hiểu là trả đủ. Người bán xoá số cũ để gõ số mới, lỡ bấm Lưu lúc ô đang trống là khoản nợ biến khỏi sổ.
- **Quyết định:** giao diện bắt gõ số, hoặc bấm **Trả đủ** / **Nợ hết (0 đ)**. API vẫn hiểu "không gửi" là trả đủ như hợp đồng cũ.
- **Lý do:** đây là tiền. Không chắc thì hỏi lại, không đoán.

## D37 — Hai chương trình tự thử trên app thật — chốt 26/12/2026
- **Bối cảnh:** 117 test chạy riêng từng lớp, không có MySQL thật nên không thử được chuyện "hai người cùng bấm một lúc". Phần thử đó trước đây làm bằng tay, không chạy lại được.
- **Quyết định:** viết `tools/ThuDongThoi.java` và `tools/ThuBaoMat.java`, chạy bằng một lệnh, chỉ chạy được ở chế độ demo.
- **Đã cân nhắc:** dùng công cụ có sẵn như JMeter. Phải cài thêm, và nó đo tốc độ là chính, còn ở đây cần xem **số có đúng không**.
- **Cách biết chương trình thử không báo bừa:** cố tình bỏ khoá trong code rồi chạy lại, chương trình báo hỏng ngay (`tools/README.md`).

## Ghi chú: giải thích tên đề tài "vật liệu xây dựng"
> Cửa hàng kinh doanh nhóm vật liệu và thiết bị hoàn thiện công trình: gạch ốp lát, thiết bị vệ sinh, vật tư điện nước, cùng thiết bị gia dụng đi kèm khi khách làm nhà — thực tế thường gọi chung là cửa hàng vật liệu xây dựng – điện nước. Hệ thống quản lý theo nhóm hàng tùy chỉnh, không gắn cứng loại hàng, nên áp dụng cho toàn bộ mặt hàng của cửa hàng.

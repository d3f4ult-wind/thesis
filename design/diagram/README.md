# design/diagram – mã nguồn các biểu đồ của báo cáo (bản refactor `E:\thesis`)

> Cập nhật 26/12/2026. Nội dung bám theo code thật trong `E:\thesis` (quyền lấy từ `config/SecurityConfig.java` + các trang `frontend/`,
> bảng lấy từ `db/migration` V0001–V0008, phụ thuộc gói lấy từ lệnh `import`) và các góp ý của chủ quán sau buổi demo (GY-1 … GY-5).
> Ngày 25/12/2026 mình vẽ lại 27 hình cho chữ to hơn (in A4 đọc được): bớt khối, bớt chữ phụ, tách ERD làm hai hình.
> Ảnh PNG đã xuất sẵn nằm ở `report_latex/Hinhve/` – bảng đối chiếu tên ảnh ↔ mã nguồn: `report_latex/HUONG_DAN_HINH.md` mục 1.

Mỗi biểu đồ có **mã để bạn tự vẽ lại / sửa tay**. Hình mình vẽ chỉ là bản đầu – định dạng bạn muốn có thể khác, cứ sửa thoải mái,
sửa xong xuất PNG **đè đúng tên** trong `report_latex/Hinhve/` là báo cáo tự cập nhật.

## 1. Cách mở từng loại mã

| Loại file | Mở / sửa bằng | Ghi chú |
|---|---|---|
| `usecase.drawio` | draw.io (https://app.diagrams.net hoặc bản cài máy): **File → Open from → Device** | **Bản chính cho use case**: 6 trang, hình UML chuẩn (người que, elip, khung hệ thống, gói), kéo thả sửa trực tiếp. Xuất: **File → Export as → PNG** (Zoom 200 %, Border 10) |
| `mockup-ban-hang.drawio` | draw.io, như trên | Phác thảo khung xám của màn hình bán hàng (máy tính và điện thoại), kéo thả sửa trực tiếp |
| `*.mmd` (Mermaid) | Dán vào https://mermaid.live để xem ngay; hoặc draw.io: **Arrange → Insert → Advanced → Mermaid…** | Trong draw.io, một số loại (flowchart) chèn thành hình sửa được, loại khác (sequence) thành 1 ảnh – bấm đúp để sửa mã |
| `*.puml` (PlantUML) | Dán vào https://www.plantuml.com/plantuml ; hoặc draw.io: **Arrange → Insert → Advanced → PlantUML…** (bản draw.io mới) | Dùng cho biểu đồ cần ký hiệu UML chuẩn mà Mermaid làm kém: gói, lớp theo gói, triển khai; use case (bản phụ) |
| `scripts/gen_usecase.py` | `python scripts/gen_usecase.py <thư-mục-ra>` (cần `pip install cairocffi` để xuất PNG) | Sinh cùng lúc `usecase.drawio`, `usecase/*.puml`, `usecase/*.mmd` và PNG từ **một** mô hình. Đã sửa tay `.drawio` thì **đừng chạy lại** (bị ghi đè) |

Dòng bắt đầu bằng `%%` (Mermaid) hoặc `'` (PlantUML) là chú thích – dán cả vào cũng không sao.

## 2. Danh sách file

| File | Biểu đồ | Dùng ở |
|---|---|---|
| `usecase.drawio` + `usecase/00…05.{mmd,puml}` | Use case tổng quát + 5 phân rã (Tài khoản, Sản phẩm, Kho, Bán hàng, Báo cáo) | Chương 2 |
| `report/activity-01-quy-trinh-ban-hang.mmd` | Quy trình bán hàng (có bước cho khách xem ảnh mẫu, in hoá đơn) | Chương 2 |
| `report/activity-02 … 05` | Luân chuyển kho, xác nhận đơn, nhập hàng, kiểm kê | Chương 2, Phụ lục A |
| `mockup-ban-hang.drawio` | Phác thảo màn hình bán hàng | Chương 4.2 |
| `report/arch-01-kien-truc.mmd` | Kiến trúc tổng thể | Chương 4.1 |
| `report/package-01-tong-quan.{puml,mmd}` | Biểu đồ gói `com.thesis.backend` + phụ thuộc | Chương 4.1 |
| `report/class-01-ban-hang-kho.{puml,mmd}` | Lớp của order / inventory / catalog theo gói Java thật (+ ảnh sản phẩm) | Chương 4.1 |
| `report/class-02-chi-tiet.mmd` | 6 lớp chủ đạo (thuộc tính, phương thức) | Chương 4.2 |
| `erd-01-ban-hang-kho.mmd` | ERD phần bán hàng và kho | Chương 4.2 (`erd.png`) |
| `erd-02-tai-khoan-danh-muc.mmd` | ERD phần tài khoản, danh mục, nhật ký | Chương 4.2 (`erd_tai_khoan.png`) |
| `erd.mmd` | ERD đủ 13 bảng trong một hình, để xem trên máy (in A4 thì chữ quá nhỏ) | không đưa vào báo cáo |
| `report/deploy-01-tai-quan.{puml,mmd}` | Triển khai cách 1: PC Windows tại quán + Cloudflare Tunnel | Chương 4.5 |
| `report/deploy-02-cloud.{puml,mmd}` | Triển khai cách 2: Oracle Cloud + Docker Compose (Caddy, app, MySQL) | Chương 4.5 |
| `sequence/01-dang-nhap.mmd` | Đăng nhập bằng SĐT, JWT 15 phút + tự làm mới (refresh 7 ngày) | Chương 5.3 |
| `sequence/02-doi-nguoi-bang-pin.mmd` | Đổi người bằng PIN (sai 5 lần thì khoá PIN của người bị thử, khoá lâu dần) | Chương 5.3 |
| `sequence/03-xac-nhan-don-ban-hang.mmd` | Xác nhận đơn + trừ kho trong 1 giao dịch | Chương 4.2 |
| `sequence/04-thu-no.mmd` | Thu nợ (khoá dòng đơn, so số cũ trên màn hình, nhân viên không được giảm số đã trả) | (dự phòng) |
| `sequence/05-huy-don-hoan-kho.mmd` | Huỷ đơn, hoàn kho | Chương 4.2 |
| `sequence/06-nhap-hang.mmd`, `07-kiem-ke.mmd` | Nhập hàng, kiểm kê | (dự phòng) |
| `sequence/08-bao-cao-va-xuat-excel.mmd` | Báo cáo doanh thu + Excel S1a-HKD | Chương 4.2 |
| `sequence/09-xu-ly-loi-bat-ngo.mmd` | Lỗi bất ngờ → mã E-XXXXXX → nhật ký lỗi | Chương 5.4 |
| `sequence/10-luu-anh-san-pham.mmd` | Gắn ảnh sản phẩm (GY-1) | Chương 5.6 |
| `sequence/11-in-hoa-don.mmd` | In hoá đơn A4 / A5 / giấy cuộn (GY-2) | Chương 5.6 |

## 3. Đọc ký hiệu use case

- **Người dùng** là tác nhân trừu tượng (mọi tài khoản). **Nhân viên**, **Quản trị viên** kế thừa Người dùng; **Chủ cửa hàng** kế thừa
  Nhân viên (mũi tên tam giác rỗng). Chủ làm được mọi việc của Nhân viên.
- Nét liền = tác nhân thực hiện use case. `<<include>>`: use case gốc **luôn** làm kèm phần được gọi. `<<extend>>`: phần mở rộng chỉ xảy
  ra khi có điều kiện / người dùng chọn (điều kiện ghi trong ngoặc vuông nếu có, ví dụ `[vai trò Chủ / NV]`).
- Quyền trên hình khớp `SecurityConfig` (26/12/2026): báo cáo, huỷ đơn, kiểm kê, thêm/sửa/ẩn danh mục, **tải/xoá ảnh**, nhật ký thao tác = chỉ Chủ;
  **xem ảnh**, bán hàng, nhập hàng, thu nợ (chỉ ghi tăng), **in hoá đơn** = Chủ + Nhân viên; quản lý tài khoản, nhật ký lỗi = chỉ Quản trị viên; nhật ký tài khoản = Chủ + Quản trị viên.
  Giá nhập trên trang Sản phẩm: Nhân viên không thấy cột; Chủ thấy nhưng **che sẵn**, bấm vào ô của một món thì xem riêng món đó, bấm "Hiện hết" thì xem cả cột (tự che lại sau 30 giây).

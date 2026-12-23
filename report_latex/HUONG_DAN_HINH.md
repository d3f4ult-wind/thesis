# Hướng dẫn hình ảnh cho báo cáo ĐATN

> Cập nhật 22/12/2026 theo bản refactor `E:\thesis` và các thay đổi sau buổi demo với chủ quán (GY-1 … GY-5).

Mọi hình trong báo cáo được chèn bằng lệnh `\hinhve[độ rộng]{tên file}{chú thích}{nhãn}` (định nghĩa trong `DoAn.tex`).
- File **đã có** trong `Hinhve/` → in ảnh.
- File **chưa có** → in khung **"CHÈN HÌNH: Hinhve/…"**, báo cáo vẫn biên dịch được. Chỉ cần đặt file đúng tên vào `Hinhve/` rồi biên dịch lại, không phải sửa `.tex`.

Biên dịch: `pdflatex DoAn` → `bibtex DoAn` → `pdflatex DoAn` → `pdflatex DoAn` (hoặc `latexmk -pdf DoAn`; Overleaf / TeXstudio chọn pdfLaTeX + BibTeX).

## 1. Hình ĐÃ VẼ SẴN – mã nguồn để tự sửa nằm ở `E:\thesis\design\diagram\`

Xem `design/diagram/README.md` để biết cách mở từng loại mã trong draw.io / mermaid.live / plantuml.com.
Sửa xong thì xuất PNG **đè đúng tên file** ở cột 1 (nên xuất độ phân giải cao: Mermaid `-s 3`, draw.io Zoom 200 %).

| File trong `Hinhve/` | Mã nguồn (trong `design/diagram/`) | Vị trí trong báo cáo |
|---|---|---|
| `usecase_tong_quat.png` | `usecase.drawio` trang 1 (hoặc `usecase/00-tong-quat.mmd`, `.puml`) | Chương 2 – use case tổng quát |
| `usecase_tai_khoan.png` | `usecase.drawio` trang 2 (`usecase/01-tai-khoan.*`) | Chương 2 |
| `usecase_san_pham.png` | `usecase.drawio` trang 3 (`usecase/02-san-pham.*`) | Chương 2 |
| `usecase_kho.png` | `usecase.drawio` trang 4 (`usecase/03-kho.*`) | Chương 2 |
| `usecase_ban_hang.png` | `usecase.drawio` trang 5 (`usecase/04-ban-hang.*`) | Chương 2 |
| `usecase_bao_cao.png` | `usecase.drawio` trang 6 (`usecase/05-bao-cao.*`) | Chương 2 |
| `activity_ban_hang.png` | `report/activity-01-quy-trinh-ban-hang.mmd` (thêm xem ảnh mẫu + in hoá đơn) | Chương 2 – quy trình bán hàng |
| `activity_kho.png` | `report/activity-02-luan-chuyen-kho.mmd` | Chương 2 |
| `activity_xac_nhan_don.png` | `report/activity-03-xac-nhan-don.mmd` | Chương 2 |
| `activity_nhap_hang.png` | `report/activity-04-nhap-hang.mmd` | Phụ lục A (tệp `Chuong/Phu_luc_B.tex`) |
| `activity_kiem_ke.png` | `report/activity-05-kiem-ke.mmd` | Phụ lục A (tệp `Chuong/Phu_luc_B.tex`) |
| `kien_truc.png` | `report/arch-01-kien-truc.mmd` (JWT, Caffeine, ProblemDetail) | Chương 4 – kiến trúc |
| `package_tong_quan.png` | `report/package-01-tong-quan.puml` (bản Mermaid: `.mmd`) | Chương 4 – biểu đồ gói |
| `class_goi_ban_hang_kho.png` | `report/class-01-ban-hang-kho.puml` (bản Mermaid: `.mmd`) | Chương 4 – thiết kế chi tiết gói |
| `class_chi_tiet.png` | `report/class-02-chi-tiet.mmd` | Chương 4 – thiết kế lớp |
| `erd.png` | `erd.mmd` (bảng `account`, `product_image`) | Chương 4 – ERD |
| `seq_xac_nhan_don.png` | `sequence/03-xac-nhan-don-ban-hang.mmd` | Chương 4 |
| `seq_huy_don.png` | `sequence/05-huy-don-hoan-kho.mmd` | Chương 4 |
| `seq_bao_cao_excel.png` | `sequence/08-bao-cao-va-xuat-excel.mmd` | Chương 4 |
| `trien_khai_tai_quan.png` | `report/deploy-01-tai-quan.puml` (bản Mermaid: `.mmd`) | Chương 4 – triển khai cách 1 |
| `trien_khai_cloud.png` | `report/deploy-02-cloud.puml` (bản Mermaid: `.mmd`) | Chương 4 – triển khai cách 2 |
| `seq_dang_nhap.png` | `sequence/01-dang-nhap.mmd` (JWT + làm mới) | Chương 5.3 |
| `seq_doi_nguoi_pin.png` | `sequence/02-doi-nguoi-bang-pin.mmd` | Chương 5.3 |
| `seq_xu_ly_loi.png` | `sequence/09-xu-ly-loi-bat-ngo.mmd` | Chương 5.4 |
| `seq_luu_anh.png` | `sequence/10-luu-anh-san-pham.mmd` | Chương 5.6 |
| `seq_in_hoa_don.png` | `sequence/11-in-hoa-don.mmd` | Chương 5.6 |

Ghi chú:
- Ảnh Mermaid xuất ngày 22/12/2026 bằng `mmdc -t neutral -b white -s 3 -i <nguồn> -o Hinhve/<file>` (đen trắng, in cho rõ).
- Ảnh PlantUML xuất bằng `plantuml -tpng -charset UTF-8 -Sdpi=200 <nguồn>.puml` rồi đổi tên theo cột 1.
- Ảnh use case sinh bằng `design/diagram/scripts/gen_usecase.py` – vẽ **đúng toạ độ** như file `usecase.drawio`. Nếu bạn sửa trong
  draw.io: **File → Export as → PNG** (Zoom 200 %, Border 10, nền trắng), lưu đè đúng tên.
- `trien_khai.png` (mô hình VPS cũ, Java 17) **không còn dùng** – có thể xoá.

## 2. Ảnh mockup (Chương 4, mục 4.2.1)

| Tên file | Nội dung |
|---|---|
| `mockup_ban_hang.png` | Bản **thiết kế** màn bán hàng (phác thảo đã đưa chủ quán xem). Không có mockup riêng thì dùng ảnh bản demo đầu tiên và sửa chú thích |

## 3. Hình BẠN CẦN TỰ CHỤP – giao diện (Chương 4, mục 4.3.3)

Chạy bản demo (`.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"`), đăng nhập bằng tài khoản **chủ cửa hàng** demo
(số điện thoại 09000000xx – xem `REFACTOR.md` mục 7), chụp màn hình (trình duyệt 100 %, cửa sổ ~1366 px, cắt bỏ thanh trình duyệt):

| Tên file | Chụp gì |
|---|---|
| `ui_ban_hang.png` | Màn Bán hàng: đã tìm 1 sản phẩm **có ảnh**, giỏ có 2–3 món, thấy tồn kho + màu trạng thái; nếu được thì mở hộp thanh toán để thấy ô tiền 80.000 + dòng chữ "Tám mươi nghìn đồng" |
| `ui_san_pham.png` (MỚI) | Màn Sản phẩm (tài khoản Chủ): có ảnh thu nhỏ, cột giá nhập **đang bị che** (••••••); có thể ghép thêm form sửa sản phẩm với phần ảnh xem trước |
| `ui_hoa_don.png` (MỚI) | Ghép 2 ảnh cạnh nhau: cùng một đơn in **A5** và **giấy cuộn 80 mm** (trang `invoice.html`, chọn khổ ở thanh trên) – nên điền `APP_SHOP_*` trước để có phần đầu hoá đơn |
| `ui_thieu_hang.png` | Hộp cảnh báo không đủ hàng khi xác nhận đơn (đặt số lượng > tồn rồi bấm Xác nhận) |
| `ui_don_hang.png` | Màn Đơn hàng: bật lọc "Còn nợ", mở chi tiết 1 đơn có nút Thu nợ / In hoá đơn / Huỷ |
| `ui_kho.png` | Màn Kho: danh sách sắp hết + sổ kho của 1 sản phẩm |
| `ui_bao_cao.png` | Màn Báo cáo, thẻ Doanh thu theo tháng (có nút Tải Excel) |
| `ui_excel_s1a.png` | File Excel sổ doanh thu S1a-HKD mở trong Excel |
| `ui_dien_thoai.png` | Màn bán hàng trên điện thoại (F12 → chế độ thiết bị, 360 × 800) |

## 4. Các chỗ còn đánh dấu TODO(SV) trong `.tex`

Tìm chuỗi `TODO(SV)` trong thư mục `report_latex/` (VS Code: Ctrl+Shift+F). Gồm: học hàm học vị GVHD, ngày phỏng vấn, lời cảm ơn,
cột **Kết quả** của các ca kiểm thử tay (lệnh `\kq` in ra "…"), **kết quả `.\mvnw.cmd test`** (Phụ lục B, tệp `Chuong/Phu_luc_C.tex` – các ô "…"),
kết quả in thử trên máy in thật, phương án triển khai chủ quán chọn, kết quả dùng thử tại quán, tên chính xác Thông tư 152 trong `.bib`.

# Hướng dẫn hình ảnh cho báo cáo ĐATN

> Cập nhật 25/12/2026: vẽ lại 27 hình cho chữ đủ to khi in, tách ERD làm hai hình, thêm phác thảo màn hình và 9 ảnh chụp giao diện.

Mọi hình trong báo cáo được chèn bằng lệnh `\hinhve[độ rộng]{tên file}{chú thích}{nhãn}` (định nghĩa trong `DoAn.tex`).
- Hình tự nằm ở chỗ vừa trong trang (đầu trang, cuối trang hoặc giữa chữ), để không còn trang trống. Hình nào phải nằm đúng chỗ gọi nó thì dùng `\hinhvecodinh`, cách ghi y hệt.
- Hình rất rộng (biểu đồ gói, biểu đồ lớp theo gói, ERD) dùng `\hinhvexoay{…}`: xoay ngang, nằm riêng một trang.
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
| `activity_ban_hang.png` | `report/activity-01-quy-trinh-ban-hang.mmd` (thêm xem ảnh mẫu + in hóa đơn) | Chương 2 – quy trình bán hàng |
| `activity_kho.png` | `report/activity-02-luan-chuyen-kho.mmd` | Chương 2 |
| `activity_xac_nhan_don.png` | `report/activity-03-xac-nhan-don.mmd` | Chương 2 |
| `activity_nhap_hang.png` | `report/activity-04-nhap-hang.mmd` | Phụ lục A (tệp `Chuong/Phu_luc_B.tex`) |
| `activity_kiem_ke.png` | `report/activity-05-kiem-ke.mmd` | Phụ lục A (tệp `Chuong/Phu_luc_B.tex`) |
| `kien_truc.png` | `report/arch-01-kien-truc.mmd` (JWT, Caffeine, ProblemDetail) | Chương 4 – kiến trúc |
| `package_tong_quan.png` | `report/package-01-tong-quan.puml` (bản Mermaid: `.mmd`) | Chương 4 – biểu đồ gói |
| `class_goi_ban_hang_kho.png` | `report/class-01-ban-hang-kho.puml` (bản Mermaid: `.mmd`) | Chương 4 – thiết kế chi tiết gói |
| `class_chi_tiet.png` | `report/class-02-chi-tiet.mmd` | Chương 4 – thiết kế lớp |
| `erd.png` | `erd-01-ban-hang-kho.mmd` | Chương 4 – ERD phần bán hàng và kho |
| `erd_tai_khoan.png` | `erd-02-tai-khoan-danh-muc.mmd` | Chương 4 – ERD phần tài khoản, danh mục, nhật ký |
| `mockup_ban_hang.png` | `mockup-ban-hang.drawio` | Chương 4 – phác thảo màn hình bán hàng |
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
- **Cỡ chữ:** trang A4 rộng 425 điểm. Chữ trong hình in ra (pt) = cỡ chữ trong nguồn × 425 ÷ bề rộng hình. Nên giữ từ 6 pt trở lên:
  hình càng rộng thì chữ in ra càng nhỏ, vì vậy thêm khối thì bớt chữ, hoặc tách thành hai hình.
- Ảnh Mermaid: `mmdc -b white -s 3 -w 2400 -i <nguồn> -o Hinhve/<file>`, hoặc dán vào mermaid.live rồi tải PNG. Cỡ chữ và màu đã đặt sẵn ở dòng
  `%%{init: …}%%` đầu mỗi file, không cần chọn theme. Xuất xong cắt bớt viền trắng.
- Ảnh PlantUML: `plantuml -tpng -charset UTF-8 -Sdpi=288 <nguồn>.puml` rồi đổi tên theo cột 1.
- Ảnh use case sinh bằng `design/diagram/scripts/gen_usecase.py` – vẽ **đúng toạ độ** như file `usecase.drawio`. Nếu bạn sửa trong
  draw.io: **File → Export as → PNG** (Zoom 200 %, Border 10, nền trắng), lưu đè đúng tên. Phác thảo màn hình cũng xuất như vậy.
- `erd.mmd` là ERD đủ 13 bảng trong một hình, để xem trên máy (in ra thì chữ quá nhỏ).
- `trien_khai.png` (mô hình VPS cũ, Java 17), `IoT.png`, `Picture1.png` … `Picture3.png` **không dùng** – có thể xoá.

## 2. Ảnh giao diện (Chương 4, mục 4.3.3) – ĐÃ CHỤP SẴN từ bản demo ngày 25/12/2026

| Tên file | Nội dung |
|---|---|
| `ui_ban_hang.png` | Màn Bán hàng: nhóm Gạch ốp lát, giỏ 3 món, một món bớt giá |
| `ui_san_pham.png` | Màn Sản phẩm, tài khoản Chủ: có ảnh nhỏ, cột giá nhập đang được che, một món đang xem riêng |
| `ui_hoa_don.png` | Cùng một đơn in khổ A5 và giấy cuộn 80 mm |
| `ui_thieu_hang.png` | Hộp báo không đủ hàng (trái), ô thu thêm tiền nợ (phải) |
| `ui_don_hang.png` | Màn Đơn hàng trong ngày: có đơn trả đủ, đơn đặt cọc, đơn đã hủy |
| `ui_kho.png` | Màn Kho: danh sách sắp hết / hết hàng |
| `ui_bao_cao.png` | Màn Báo cáo, thẻ Doanh thu, tháng 12/2026 |
| `ui_excel_s1a.png` | File Excel sổ doanh thu S1a-HKD |
| `ui_dien_thoai.png` | Màn bán hàng trên điện thoại rộng 390 px |

Ảnh gạch, keo trong hình là ảnh mẫu do máy vẽ, không phải ảnh thật. Khi quán đã nhập ảnh thật thì nên chụp lại cho đẹp.

**Cách chụp lại:** chạy bản demo (`.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"`), đăng nhập `0900000002` / `me123` (Chủ cửa hàng),
trình duyệt để 100 %, cửa sổ rộng khoảng 1320 px, cắt bỏ thanh trình duyệt, lưu đè đúng tên file ở bảng trên.

## 3. Phác thảo màn hình (Chương 4, mục 4.2.1)

`mockup_ban_hang.png` là bản phác thảo khung xám, mình vẽ lại theo bố cục đang dùng. Nếu bạn còn giữ bản vẽ (kể cả vẽ tay) đã đưa chủ quán xem lúc
thiết kế thì nên thay bằng bản đó.

## 4. Các chỗ còn đánh dấu TODO(SV) trong `.tex`

Tìm chuỗi `TODO(SV)` trong thư mục `report_latex/` (VS Code: Ctrl+Shift+F). Gồm: học hàm học vị GVHD, ngày phỏng vấn, lời cảm ơn,
cột **Kết quả** của các ca kiểm thử tay (lệnh `\kq` in ra "…"), **kết quả `.\mvnw.cmd test`** (Phụ lục B, tệp `Chuong/Phu_luc_C.tex` – các ô "…"),
kết quả in thử trên máy in thật, phương án triển khai chủ quán chọn, kết quả dùng thử tại quán.

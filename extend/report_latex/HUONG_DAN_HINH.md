# Hướng dẫn hình ảnh và những chỗ phải tự điền trong báo cáo

> Cho bản ở nhánh `main`, viết ngày 28/12/2026. File PDF đã biên dịch sẵn: `extend/BAO_CAO_ban_main.pdf`.

## 1. Biên dịch

Trên Overleaf: nén cả thư mục `report_latex` thành file zip rồi chọn **New Project → Upload Project**. File chính là `DoAn.tex`, trình biên dịch **pdfLaTeX**.

Trên máy có TeX Live hoặc MiKTeX, mở terminal trong thư mục này:

```
latexmk -pdf DoAn
```

## 2. Hình được chèn bằng lệnh nào

| Lệnh | Dùng khi |
|---|---|
| `\hinhve[độ rộng]{file}{chú thích}{nhãn}` | Hình thường. LaTeX tự chọn chỗ vừa (đầu trang, cuối trang hoặc giữa chữ) để không để trống |
| `\hinhvecodinh[...]{...}{...}{...}` | Hình phải nằm đúng chỗ gọi nó |
| `\hinhvexoay{...}{...}{...}` | Hình rất rộng, xoay ngang, chiếm một trang (biểu đồ gói, hai hình ERD) |
| `\hinhvecao{...}{...}{...}` | Hình rất cao, chiếm một trang (biểu đồ trình tự lưu đơn) |

Đặt ảnh đúng tên vào `Hinhve/` là hình tự hiện, không phải sửa `.tex`. Thiếu file nào thì chỗ đó in khung "CHÈN HÌNH", báo cáo vẫn biên dịch được.

Mã nguồn của 29 biểu đồ và bảng "file nào ra hình nào" nằm ở `extend/diagram/README.md`.

## 3. Ảnh chụp giao diện

Chụp ngày 28/12/2026 từ bản chạy thử có 100 đơn mẫu. Ảnh gạch, keo trong hình do máy vẽ, không phải ảnh thật. Khi quán đã nhập hàng thật thì nên chụp lại cho đẹp.

| Tên file | Nội dung |
|---|---|
| `ui_ban_hang.png` | Trang Bán hàng, giỏ có hai món |
| `ui_thieu_hang.png` | Hộp báo thiếu hàng (trái), chi tiết đơn còn nợ và ô thu nợ (phải) |
| `ui_hoa_don.png` | Cùng một đơn in khổ A5 và giấy cuộn 80 mm |
| `ui_don_hang.png` | Trang Đơn hàng |
| `ui_san_pham.png` | Trang Sản phẩm, tài khoản Chủ, giá nhập đang che, một món đang xem riêng |
| `ui_nhap_excel.png` | Bước xem lại khi nhập sản phẩm từ Excel, có ô tô đỏ |
| `ui_kho.png`, `ui_so_kho.png` | Trang Kho: thẻ Tồn kho và thẻ Sổ kho |
| `ui_thong_ke.png` | Trang Thống kê, thẻ Doanh thu, 30 ngày |
| `ui_dien_thoai.png` | Bán hàng, thanh toán, thống kê trên điện thoại |
| `ui_excel_s1a.png` | File Excel sổ doanh thu S1a-HKD |
| `ui_quan_tri.png` | Trang Tài khoản của quản trị viên |

**Chụp lại:** trình duyệt để 100 %, cửa sổ rộng khoảng 1320 px, chụp phần trang web (không lấy thanh địa chỉ), lưu đè đúng tên ở bảng trên. Ảnh điện thoại thì bấm F12, bấm biểu tượng điện thoại, chọn rộng 390 px.

## 4. Những chỗ bạn phải tự điền

Mở thư mục này bằng VS Code, bấm Ctrl+Shift+F, tìm `TODO(SV)`. Danh sách:

| Ở đâu | Việc |
|---|---|
| Bìa, lời cảm ơn | Học hàm học vị của thầy, tên người đồng nghiệp (nếu bạn ấy đồng ý). **Hỏi thầy xem trường có yêu cầu khai báo việc dùng công cụ AI không**, có thì ghi vào lời cảm ơn |
| Chương 1 | Đọc kỹ đoạn "Website này có hai bản", sửa cho đúng ai làm phần nào, **nói trước với thầy** |
| Chương 1, chương 3 | Phiếu giao nhiệm vụ ghi **MySQL**, bản này dùng **PostgreSQL**. Hỏi thầy trước khi nộp |
| Chương 2 | Ngày hai buổi phỏng vấn; cho chủ quán chạy thử bản này rồi sửa lại câu "chưa được chạy thử lại" |
| Chương 4, mục 4.4 | Các ô `…` ở cột Kết quả là ca phải tự bấm thử. Bấm xong thì thay `\kq` bằng "Đạt" hoặc "Không đạt" |
| Chương 4, mục 4.5 | Chủ quán chọn cách triển khai nào |
| Chương 5, mục 5.4 | Kết quả đọc thử vài bảng giá thật khi đã có khoá Gemini |
| Chương 5, mục 5.6 và chương 6 | Các đoạn rút kinh nghiệm viết theo giọng của bạn, đọc lại và sửa theo suy nghĩ thật |
| Phụ lục B | Chạy lại `mvnw.cmd test` trên máy bạn, ghi ngày và số ca |

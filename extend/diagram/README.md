# Mã nguồn các biểu đồ trong báo cáo

Mỗi hình trong báo cáo đều có mã nguồn ở đây để bạn tự vẽ lại hoặc sửa tay. Hình có sẵn chỉ là bản đầu, định dạng chuẩn của bạn có thể khác.

Sửa xong thì xuất ra PNG, **đặt đúng tên cũ** vào `extend/report_latex/Hinhve/`, biên dịch lại là báo cáo có hình mới, không phải đụng vào file `.tex`.

## 1. Mở từng loại file bằng gì

| Loại file | Mở bằng | Ghi chú |
|---|---|---|
| `*.drawio` | https://app.diagrams.net, **File → Open from → Device** | Kéo thả sửa trực tiếp. Xuất: **File → Export as → PNG**, Zoom 200 %, Border 10 |
| `*.mmd` (Mermaid) | Dán vào https://mermaid.live là thấy hình. Hoặc trong draw.io: **Arrange → Insert → Advanced → Mermaid** | Dòng bắt đầu bằng `%%` là chú thích, dán cả vào cũng được |
| `*.puml` (PlantUML) | Dán vào https://www.plantuml.com/plantuml. Hoặc trong draw.io: **Arrange → Insert → Advanced → PlantUML** | Dùng cho biểu đồ gói, lớp, use case vì có đúng ký hiệu UML |

Một hình có cả bản `.drawio` lẫn `.mmd` thì hình trong báo cáo lấy từ bản `.drawio`. Bản `.mmd` để bạn sửa nhanh bằng chữ nếu quen Mermaid hơn, bố cục sẽ hơi khác.

## 2. File nào ra hình nào

| Hình trong báo cáo (`Hinhve/`) | Mã nguồn | Ở đâu trong báo cáo |
|---|---|---|
| `usecase_tong_quat.png` | `usecase.drawio` trang 1, hoặc `usecase/00-tong-quat` | Chương 2, mục 2.2 |
| `usecase_tai_khoan.png` | `usecase.drawio` trang 2, hoặc `usecase/01-tai-khoan` | Chương 2, mục 2.2 |
| `usecase_san_pham.png` | `usecase.drawio` trang 3, hoặc `usecase/02-san-pham` | Chương 2, mục 2.2 |
| `usecase_kho.png` | `usecase.drawio` trang 4, hoặc `usecase/03-kho` | Chương 2, mục 2.2 |
| `usecase_ban_hang.png` | `usecase.drawio` trang 5, hoặc `usecase/04-ban-hang` | Chương 2, mục 2.2 |
| `usecase_bao_cao.png` | `usecase.drawio` trang 6, hoặc `usecase/05-bao-cao` | Chương 2, mục 2.2 |
| `activity_ban_hang.png` | `report/activity-01-quy-trinh-ban-hang.mmd` | Chương 2, mục 2.2 |
| `activity_kho.png` | `report/activity-02-luan-chuyen-kho.mmd` | Chương 2, mục 2.2 |
| `activity_xac_nhan_don.png` | `report/activity-03-xac-nhan-don.mmd` | Chương 2, mục 2.3 |
| `activity_nhap_hang.png` | `report/activity-04-nhap-hang.mmd` | Phụ lục A |
| `activity_kiem_ke.png` | `report/activity-05-kiem-ke.mmd` | Phụ lục A |
| `activity_nhap_hang_loat.png` | `report/activity-06-nhap-hang-loat.mmd` | Chương 5, mục 5.4 |
| `kien_truc.png` | `report/arch-01-kien-truc.drawio` | Chương 4, mục 4.1 |
| `package_tong_quan.png` | `report/package-01-tong-quan.puml` (bản Mermaid: `.mmd`) | Chương 4, mục 4.1 |
| `class_goi_ban_hang_kho.png` | `report/class-01-ban-hang-kho.drawio` (bản chữ: `.puml`, `.mmd`) | Chương 4, mục 4.1 |
| `class_chi_tiet.png` | `report/class-02-chi-tiet.drawio` (bản Mermaid: `.mmd`) | Chương 4, mục 4.2 |
| `mockup_ban_hang.png` | `mockup-ban-hang.drawio` | Chương 4, mục 4.2 |
| `erd.png` | `erd-01-ban-hang-kho.drawio` (bản Mermaid: `.mmd`) | Chương 4, mục 4.2 |
| `erd_tai_khoan.png` | `erd-02-tai-khoan-san-pham.drawio` (bản Mermaid: `.mmd`) | Chương 4, mục 4.2 |
| `seq_xac_nhan_don.png` | `sequence/03-luu-don-ban-hang.mmd` | Chương 4, mục 4.2 |
| `seq_huy_don.png` | `sequence/04-huy-don.mmd` | Chương 4, mục 4.2 |
| `seq_bao_cao_excel.png` | `sequence/05-thong-ke-va-xuat-excel.mmd` | Chương 4, mục 4.2 |
| `seq_in_hoa_don.png` | `sequence/08-in-hoa-don.mmd` | Phụ lục A |
| `trien_khai_docker.png` | `report/deploy-01-docker-compose.drawio` | Chương 4, mục 4.5 |
| `seq_dang_nhap.png` | `sequence/01-dang-nhap.mmd` | Chương 5, mục 5.3 |
| `seq_doi_nguoi_pin.png` | `sequence/02-doi-nguoi-bang-pin.mmd` | Chương 5, mục 5.3 |
| `seq_doc_anh_ai.png` | `sequence/09-doc-san-pham-tu-anh.mmd` | Chương 5, mục 5.4 |
| `seq_xu_ly_loi.png` | `sequence/06-xu-ly-loi.mmd` | Chương 5, mục 5.5 |
| `seq_luu_anh.png` | `sequence/07-luu-anh-san-pham.mmd` | Phụ lục A |
| (không đưa vào báo cáo) | `erd.mmd`: cả 16 bảng trong một hình, để xem trên máy. In ra A4 thì chữ quá nhỏ | |

Các hình `ui_*.png` là ảnh chụp màn hình, không có mã nguồn. Cách chụp lại: `extend/report_latex/HUONG_DAN_HINH.md`.

## 3. Đọc ký hiệu use case

- Mũi tên tam giác rỗng: người ở đuôi mũi tên làm được mọi việc của người ở đầu mũi tên. Chủ cửa hàng → Nhân viên → Người dùng.
- Nét liền: người này làm được việc này.
- `<<include>>`: việc gốc **lúc nào cũng** kéo theo việc kia. Lưu đơn thì luôn trừ kho.
- `<<extend>>`: việc thêm, **có lúc** mới làm. Lưu đơn xong có thể in hoá đơn, không in cũng được.

Hỏi nhanh để phân biệt: "Bỏ việc kia đi thì việc gốc còn xong không?" Không xong thì là include, vẫn xong thì là extend.

`usecase.drawio`, `usecase/*.puml`, `usecase/*.mmd` cùng sinh ra từ `scripts/gen_usecase.py`. Đã sửa tay file `.drawio` thì đừng chạy lại script, nó sẽ ghi đè.

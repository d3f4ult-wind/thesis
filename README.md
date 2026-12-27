# Hệ thống quản lý bán hàng và tồn kho cho cửa hàng vật liệu xây dựng

Đồ án tốt nghiệp. App web cho một cửa hàng gia đình ba người bán: bán hàng, theo dõi nợ, nhập hàng, kiểm kê, xem doanh thu, in hoá đơn, xuất sổ doanh thu Excel.

- **Backend:** Java 25, Spring Boot 4.0, MySQL 8
- **Giao diện:** HTML, Bootstrap 5, JavaScript thuần (8 trang), dùng được trên điện thoại
- **Test:** 117 ca tự động, thêm hai chương trình tự thử trên app thật

## Chạy thử với dữ liệu mẫu

Cần có JDK 25 và MySQL 8 đang chạy.

```powershell
cd E:\thesis\backend
copy .env.example .env      # chỉ lần đầu; mở .env điền user, mật khẩu MySQL và JWT_SECRET
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"
```

Mở http://localhost:8080, bấm **Tài khoản dùng thử** để chọn người đăng nhập. App tự tạo database `<tên>_demo` và nạp sẵn 47 sản phẩm, khoảng 145 đơn hàng.

**Chạy với dữ liệu thật** (database trống): bỏ phần `"-Dspring-boot.run.profiles=demo"`. Đăng nhập bằng SĐT và mật khẩu ADMIN ghi trong `.env`, rồi tạo tài khoản cho chủ quán.

**Chạy test:** `.\mvnw.cmd test` (MySQL phải đang chạy).

## Đọc gì trước

| Bạn muốn | Đọc |
|---|---|
| Hiểu app làm gì, vì sao làm như vậy | [`design/GIAI_THICH_NGHIEP_VU.md`](design/GIAI_THICH_NGHIEP_VU.md) – **bắt đầu từ đây** |
| Tra đầy đủ mọi luật trước khi sửa code | [`design/NGHIEP_VU.md`](design/NGHIEP_VU.md) |
| Biết vì sao chọn cách này mà không chọn cách kia | [`design/decisions.md`](design/decisions.md) (D01–D37) |
| Trả lời câu hỏi về bảo mật | [`design/BAO_MAT.md`](design/BAO_MAT.md) |
| Sửa giao diện, gọi API | [`design/frontendInstruction.md`](design/frontendInstruction.md) |
| Xem đã sửa những gì ở đợt rà soát cuối | [`design/NHAT_KY_SUA_LOI.md`](design/NHAT_KY_SUA_LOI.md) |
| Tự thử "hai người cùng bán", tự thử bảo mật | [`tools/README.md`](tools/README.md) |
| Cài cho quán dùng thật | [`deploy/README.md`](deploy/README.md) |
| Sửa hình trong báo cáo | [`design/diagram/README.md`](design/diagram/README.md), [`report_latex/HUONG_DAN_HINH.md`](report_latex/HUONG_DAN_HINH.md) |
| Biết code cũ chuyển sang bộ khung mới thế nào | [`REFACTOR.md`](REFACTOR.md) |

## Trong thư mục có gì

```
backend/          code Java
  src/main/java/com/thesis/backend/
    controller/   nhận yêu cầu từ giao diện, trả JSON
    service/      toàn bộ luật nghiệp vụ (order, inventory, catalog, report, account, auth…)
    repository/   đọc, ghi database
    entity/       mỗi lớp ứng với một bảng
    dto/          dạng dữ liệu gửi lên và trả về
    middleware/   xét vé đăng nhập, bắt lỗi, chặn gói quá lớn
    config/       phân quyền, tài khoản ADMIN đầu tiên, kiểm tra cấu hình lúc khởi động
    shared/       phần dùng chung: giới hạn số, làm tròn tiền, băm mật khẩu, câu báo lỗi
  src/main/resources/
    db/migration/ các file tạo và đổi bảng (V0001–V0008), app tự chạy theo thứ tự
    db/demo/      dữ liệu mẫu, chỉ nạp ở chế độ demo
  src/test/       117 ca test
frontend/         8 trang giao diện, app phục vụ thẳng từ đây, sửa xong tải lại trang là thấy
tools/            hai chương trình tự thử trên app thật
design/           tài liệu và mã nguồn các biểu đồ
deploy/           cài lên máy ở quán (Windows) hoặc máy chủ thuê
report_latex/     báo cáo đồ án
```

## Ba điều phải nhớ khi sửa code

1. **Không sửa file `V000…` đã chạy.** Muốn đổi bảng thì thêm file mới (`V0009__….sql`). App so lại dấu vết các file cũ lúc khởi động, thấy khác là không chạy.
2. **Chỉ `StockLedger.record` được đổi số tồn.** Hàm này vừa đổi tồn vừa ghi sổ kho. Đổi ở chỗ khác thì tồn và sổ kho lệch nhau.
3. **Không đưa `backend/.env` lên Git.** File đó chứa mật khẩu MySQL và khoá bí mật của app.

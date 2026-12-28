# CLAUDE.md

## Tổng quan

Backend REST API của hệ thống Thesis (quản lý sản phẩm, kho, liệt kê đơn hàng để thống kê doanh thu lợi nhuận, xuất excel).
Spring Boot **4.0.10**, PostgreSQL.

## Quan trọng
1. Không được tự ý thực hiện bất kỳ thao tác nào. Khi nhận prompt thì đưa ra nhận xét|đánh giá|phương án|... nhưng tuyệt đối không được thực hiện bất kỳ điều gì khác ngoài trả lời khi không có phép. 
2. Khi cần thao tác, phải xin yêu cầu để thực hiện.
3. Khi thực hiện xong thao tác, cần liệt kê những gì đã thực hiện.
4. Không bao giờ thêm claude vào commit, merge request.

## Kiến trúc & luồng request

```
HTTP → controller (src/main/java/com/thesis/backend/controller, kế thừa BaseController)
     → service (src/main/java/com/thesis/backend/service)
     → repository (src/main/java/com/thesis/backend/service/repository)
     → PostgreSQL
```

- Cấu hình: `application.properties`.

## Quy ước code

1. **Đặt tên**: sử dụng `PascalCase`, đối với biến private sử dụng dấu gạch chân `_` ở đầu (ngoại trừ class chỉ để khai báo kiểu dữ liệu). Đối với class dto, với mỗi trường bắt buộc phải có thêm annotation `@JsonProperty` để chuyển các biến thành dạng `snake_case`.
2. **Comment**: Viết tiếng Việt, đủ để người mới đọc hiểu. Đầu mỗi file nói file này làm gì và vì sao cần. Đầu hàm quan trọng có mục đích, ví dụ, lý do, lỗi có thể ném. Trong thân hàm chỉ comment chỗ khó hoặc có lý do nghiệp vụ. Không dùng thẻ HTML trong Javadoc.
3. **Exception**: Message định nghĩa trong `ErrorMessage.java`, luôn chỉ throw 1 loại exception: `throw new ResponseStatusException(HttpStatus.xxx, ErrorMessage.Xxx);`. Không tự ý throw bất kỳ exception nào khác.
4. **UserHeader**: Thông tin client được lấy ra trong `BaseController`, qua hàm `getUserHeader`. Các service muốn sử dụng thông tin người dùng thì controller sẽ phải truyền qua các hàm.
5. **Migration**: Từ V0010 trở đi không sửa file cũ nữa, muốn đổi thì thêm file mới. Lý do: các máy đã có dữ liệu thật, sửa file cũ thì Flyway báo sai mã kiểm tra và không chạy, hoặc phải xoá hết dữ liệu.
6. **Enum và Constant**: Các giá trị trong các enum/constant luôn phải viết hoa mọi ký tự, như là trong enum `ERole` thì sẽ có `ADMIN`, `SALE`, ...
7. **Service**: Chỉ chứa các hàm trực tiếp liên quan đến nghiệp vụ chính, như là `create`, `update`, `delete`, ... Còn các hàm dùng để hỗ trợ cho các hàm trên thì đặt ở 1 class static riêng, ví dụ như có `ProductService` thì sẽ có `ProductServiceExtension` cùng 1 file, chứa các phương thức static, để cho các service khác dùng chung được.

## Luật nghiệp vụ không được phá

Giải thích đầy đủ ở `extend/nghiep-vu/NGHIEP_VU.md`. Sửa code mà đụng vào các dòng dưới đây thì phải chạy lại `./mvnw test`.

1. **Tiền** là số nguyên đồng, kiểu `long`. **Số lượng** có tối đa 2 số lẻ, kiểu `BigDecimal`. Mọi phép nhân đi qua `Money.lineTotal`, không dùng `double`.
2. **Tồn kho** chỉ đổi qua một cửa là `StockServiceExtension.record`, và phải khoá sản phẩm trước rồi mới đọc tồn. Bảng `stock` là sổ kho, chỉ thêm dòng, không sửa, không xoá.
3. **Đơn hàng** lưu xong là trừ kho ngay. Không sửa, không xoá đơn. Sai thì chủ huỷ đơn và lập đơn mới.
4. **Khoá theo một thứ tự**: mã tự sinh -> đơn hàng -> sản phẩm theo id tăng dần. Đổi thứ tự là có thể khoá chết nhau.
5. **Lưu đơn, lưu phiếu, nhập Excel** phải có `client_request_id`, bấm lưu nhiều lần cũng chỉ ra một.
6. **Nhân viên** không được nhận doanh thu, lợi nhuận, giá nhập qua API, kể cả bằng cách lọc hay sắp xếp. Kiểm quyền bằng `getManagedShop` (chủ) hoặc `getWorkingShop` (chủ và nhân viên) ở dòng đầu mỗi hàm service.
7. **Quản trị viên** không vào cửa hàng được, chỉ quản lý tài khoản, cửa hàng và xem nhật ký lỗi.

## Chạy test

```
docker compose --env-file .env.development up -d
./mvnw test
```

Test tạo database riêng tên `thesis_test` và dùng ngăn số 15 của Redis, không đụng tới dữ liệu đang dùng.

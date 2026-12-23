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
2. **Comment**: Không comment, chỉ comment nếu có yêu cầu từ prompt.
3. **Exception**: Message định nghĩa trong `ErrorMessage.java`, luôn chỉ throw 1 loại exception: `throw new ResponseStatusException(HttpStatus.xxx, ErrorMessage.Xxx);`. Không tự ý throw bất kỳ exception nào khác.
4. **UserHeader**: Thông tin client được lấy ra trong `BaseController`, qua hàm `getUserHeader`. Các service muốn sử dụng thông tin người dùng thì controller sẽ phải truyền qua các hàm.
5. **Migration**: Vì là dự án cá nhân nên migration không cần phải bất biến, có thể sửa, đổi thứ tự, thêm bớt bất cứ lúc nào và nên ưu tiên sửa thay vì tạo migration mới vá cái cũ.
6. **Enum và Constant**: Các giá trị trong các enum/constant luôn phải viết hoa mọi ký tự, như là trong enum `ERole` thì sẽ có `ADMIN`, `SALE`, ...
7. **Service**: Chỉ chứa các hàm trực tiếp liên quan đến nghiệp vụ chính, như là `create`, `update`, `delete`, ... Còn các hàm dùng để hỗ trợ cho các hàm trên thì đặt ở 1 class static riêng, ví dụ như có `ProductService` thì sẽ có `ProductServiceExtension` cùng 1 file, chứa các phương thức static, để cho các service khác dùng chung được.
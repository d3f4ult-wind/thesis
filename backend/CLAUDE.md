# CLAUDE.md — shopnet_api

## Tổng quan

Backend REST API của hệ thống Thesis (quản lý sản phẩm, kho, liệt kê đơn hàng để thống kê doanh thu lợi nhuận, xuất excel).
Spring Boot **4.0.10**, PostgreSQL.

## Kiến trúc & luồng request

```
HTTP → controller (src/main/java/com/thesis/backend/controller, kế thừa BaseController)
     → service (src/main/java/com/thesis/backend/service)
     → repository (src/main/java/com/thesis/backend/service/repository)
     → PostgreSQL
```

- Cấu hình: `application.properties`.

## Quy ước code

1. **Đặt tên**: sử dụng `PascalCase`, đối với biến private sử dụng dấu gạch chân `_` ở đầu. Đối với class dto, với mỗi trường bắt buộc phải có thêm annotation `@JsonProperty` để chuyển các biến thành dạng `snake_case`.
2. **Comment**: Không comment, chỉ comment nếu có yêu cầu từ prompt.
3. **Exception**: Message định nghĩa trong `ErrorMessage.java`, luôn chỉ throw 1 loại exception: `throw new ResponseStatusException(HttpStatus.xxx, ErrorMessage.Xxx);`. Không tự ý throw bất kỳ exception nào khác.
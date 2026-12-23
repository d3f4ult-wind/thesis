-- V0005 (thêm 21/12/2026): Ảnh sản phẩm – góp ý của chủ cửa hàng sau buổi demo (xem design/decisions.md D24).
-- Mục đích: cho khách xem kiểu dáng sản phẩm trên màn hình bán hàng trước khi vào kho lấy hàng. Ảnh KHÔNG bắt buộc.
--
-- CHỈ TẠO BẢNG MỚI: không sửa bảng product hay bất kỳ bảng / dòng dữ liệu nào đã có, nên dữ liệu cũ an toàn.
-- Không bao giờ sửa V0001–V0004 (Flyway so mã kiểm tra của file đã chạy và sẽ dừng ứng dụng nếu file bị sửa).
--
-- Cách lưu:
--   - Mỗi sản phẩm có TỐI ĐA 1 ảnh: khoá chính chính là product_id. Sản phẩm không có ảnh = không có dòng nào ở bảng này.
--   - Ảnh nằm ngay trong CSDL (cột MEDIUMBLOB, chứa được tới 16 MB) để bản sao lưu mysqldump hằng đêm tự có ảnh,
--     không phải sao lưu thêm thư mục nào. Ứng dụng chỉ nhận ảnh <= 1 MB (trình duyệt đã thu nhỏ trước khi gửi,
--     thường còn 100–300 KB), CHECK bên dưới chặn thêm một lần nữa ở tầng CSDL.
--   - content_type: chỉ 3 loại ảnh an toàn (không nhận SVG vì SVG có thể chứa mã JavaScript).
--   - updated_at có phần nghìn giây (DATETIME(3)): giao diện dùng làm "phiên bản ảnh" để trình duyệt biết ảnh đã đổi.
--   - ON DELETE CASCADE chỉ để phòng xa: dự án không xoá thật sản phẩm (chỉ ẩn), nên thực tế không bao giờ chạy.
-- Ghi / đọc bởi: service/catalog/ProductImageService (qua repository/catalog/ProductImageRepository).

CREATE TABLE product_image (
    product_id   BIGINT       NOT NULL,
    content_type VARCHAR(30)  NOT NULL,
    size_bytes   INT          NOT NULL,
    data         MEDIUMBLOB   NOT NULL,
    updated_at   DATETIME(3)  NOT NULL,
    CONSTRAINT pk_product_image PRIMARY KEY (product_id),
    CONSTRAINT fk_product_image_product FOREIGN KEY (product_id) REFERENCES product (id) ON DELETE CASCADE,
    CONSTRAINT ck_product_image_type CHECK (content_type IN ('image/jpeg', 'image/png', 'image/webp')),
    CONSTRAINT ck_product_image_size CHECK (size_bytes > 0 AND size_bytes <= 1048576)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

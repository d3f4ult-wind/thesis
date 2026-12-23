package com.thesis.backend.entity.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * ENTITY "Ảnh sản phẩm" – bảng product_image (migration V0005, thêm 21/12/2026 theo góp ý của chủ cửa hàng – D24).
 *
 * Mỗi sản phẩm có TỐI ĐA 1 ảnh, không bắt buộc. Sản phẩm không có ảnh = không có dòng nào trong bảng này.
 * Ảnh được trình duyệt thu nhỏ trước khi gửi lên (thường 100–300 KB), ứng dụng chỉ nhận ảnh <= 1 MB.
 *
 * Vì sao để ảnh ở bảng RIÊNG mà không thêm cột vào bảng product?
 *   1. Không phải sửa bảng product đang có dữ liệu thật (an toàn hơn khi nâng cấp).
 *   2. Mỗi lần đọc danh sách sản phẩm KHÔNG kéo theo dữ liệu ảnh (nặng); ảnh chỉ được đọc khi giao diện xin đúng ảnh đó.
 *
 * Lưu ý thiết kế: KHÔNG khai báo quan hệ @OneToOne tới Product ở đây – chỉ giữ productId (số). Như vậy entity
 * Product không đổi gì, và không có câu SQL nào vô tình nối (join) sang bảng ảnh.
 */
@Entity
@Table(name = "product_image")
@Getter
@Setter
@NoArgsConstructor
public class ProductImage {

    /**
     * Mã sản phẩm sở hữu ảnh – vừa là khoá chính, vừa là khoá ngoại tới product(id).
     * KHÔNG có @GeneratedValue: giá trị do code gán (bằng đúng id của sản phẩm), không tự tăng.
     */
    @Id
    @Column(name = "product_id")
    private Long productId;

    /** Loại ảnh đã được KIỂM TRA bằng nội dung file (không tin tên file): image/jpeg, image/png hoặc image/webp. */
    @Column(name = "content_type", nullable = false, length = 30)
    private String contentType;

    /** Dung lượng ảnh (byte) – lưu riêng để xem nhanh mà không phải đọc cả cột data. */
    @Column(name = "size_bytes", nullable = false)
    private int sizeBytes;

    /**
     * Nội dung ảnh (các byte của file). Kiểu byte[] trong Java tương ứng cột MEDIUMBLOB trong MySQL.
     * Chỉ được đọc khi cần trả ảnh cho trình duyệt (GET /api/products/{id}/image).
     */
    @Column(name = "data", nullable = false)
    private byte[] data;

    /**
     * Thời điểm lưu ảnh gần nhất (có phần nghìn giây). Giao diện dùng làm "phiên bản ảnh":
     * đổi ảnh -> số này đổi -> trình duyệt tải ảnh mới thay vì dùng ảnh cũ đã lưu tạm.
     */
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}

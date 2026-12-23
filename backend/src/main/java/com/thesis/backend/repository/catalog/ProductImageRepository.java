package com.thesis.backend.repository.catalog;

import com.thesis.backend.entity.catalog.ProductImage;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Truy vấn bảng product_image (ảnh sản phẩm – D24).
 *
 * "extends JpaRepository<ProductImage, Long>": Spring tự sinh sẵn các hàm findById, save, deleteById, existsById…
 * cho entity ProductImage có khoá chính kiểu Long (ở đây khoá chính = product_id).
 *
 * Chỉ service/catalog/ProductImageService được gọi repository này (quy tắc D13: module khác đi qua service).
 */
public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {

    /**
     * "Phiên bản ảnh" của nhiều sản phẩm một lúc – dùng khi trả danh sách sản phẩm cho giao diện.
     *
     * Cố ý CHỈ chọn 2 cột nhỏ (mã sản phẩm, thời điểm cập nhật), KHÔNG chọn cột data (ảnh nặng hàng trăm KB):
     * danh sách 50 sản phẩm vẫn chỉ tốn một câu SQL nhẹ.
     *
     * Ví dụ: ids = [1, 2, 3], chỉ SP 1 và 3 có ảnh -> trả 2 phần tử {productId=1, updatedAt=...}, {productId=3, ...}.
     *
     * Cú pháp:
     *   - Câu truy vấn viết bằng JPQL (dùng tên class / tên trường Java, không phải tên bảng / cột).
     *   - "AS productId", "AS updatedAt": đặt tên cho từng cột kết quả; Spring ghép vào hàm getProductId(), getUpdatedAt()
     *     của interface ImageVersion bên dưới (gọi là "projection" – chỉ lấy một phần của entity).
     *   - ":ids" + @Param("ids"): gắn danh sách Java vào chỗ :ids (giá trị được truyền riêng -> không thể bị chèn SQL).
     *
     * @param ids danh sách mã sản phẩm – KHÔNG được rỗng (service kiểm tra trước khi gọi)
     */
    @Query("SELECT i.productId AS productId, i.updatedAt AS updatedAt FROM ProductImage i WHERE i.productId IN :ids")
    List<ImageVersion> findVersions(@Param("ids") Collection<Long> ids);

    /**
     * Kết quả rút gọn của findVersions (interface "projection"): Spring tự tạo đối tượng có 2 hàm này.
     */
    interface ImageVersion {
        Long getProductId();

        LocalDateTime getUpdatedAt();
    }
}

package com.thesis.backend.entity.product;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.entity.supplier.Supplier;
import com.thesis.backend.shared.entity.HasCode;

import jakarta.persistence.*;
import lombok.*;

/**
 * Một mặt hàng bán được. Biến thể (gạch 60x60, gạch 80x80) cũng là một Product riêng, có mã, giá và tồn riêng,
 * chỉ thêm "parent" để gom lại cho dễ nhìn.
 *
 * Ở đây KHÔNG có cột tồn kho: tồn = cộng các dòng trong sổ kho (bảng stock).
 */
@Entity
@Table(name = "product")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product implements HasCode {
    /** Dùng khi người nhập bỏ trống ô đơn vị. */
    public static final String DEFAULT_UNIT_NAME = "cái";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shop_id", nullable = false, updatable = false, foreignKey = @ForeignKey(name = "fk_product_shop"))
    private Shop shop;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_category_id", foreignKey = @ForeignKey(name = "fk_product_product_category"))
    private ProductCategory productCategory;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id", foreignKey = @ForeignKey(name = "fk_product_parent"))
    private Product parent;

    /** Nhà phân phối thường lấy món này, không bắt buộc. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id", foreignKey = @ForeignKey(name = "fk_product_supplier"))
    private Supplier supplier;

    /** Đơn vị tính: cái, bộ, m², mét. Mỗi món đúng một đơn vị, không quy đổi. */
    @Builder.Default
    @Column(name = "unit_name", nullable = false, length = 50)
    private String unitName = DEFAULT_UNIT_NAME;

    @Column(name = "code", nullable = false, length = 64)
    private String code;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    /** Giá bán niêm yết. Lúc bán vẫn sửa được giá cho từng khách. */
    @Column(name = "sale_price", nullable = false)
    private Long salePrice;

    /** Giá nhập của lần nhập GẦN NHẤT, không phải giá trung bình. Máy chủ không gửi số này cho nhân viên. */
    @Column(name = "cost_price", nullable = false)
    private Long costPrice;

    @Column(name = "image_url", columnDefinition = "TEXT")
    private String imageUrl;

    /** Có theo dõi tồn không. Tắt cho những thứ không đếm được, ví dụ công lắp đặt. */
    @Builder.Default
    @Column(name = "has_stock", nullable = false)
    private Boolean hasStock = true;

    /** Ngưỡng sắp hết: tồn từ mức này trở xuống thì nhắc nhập hàng. CHỈ nhắc, không chặn bán. */
    @Builder.Default
    @Column(name = "min_stock", nullable = false, precision = 12, scale = 2)
    private BigDecimal minStock = BigDecimal.ZERO;

    /** false = ngừng kinh doanh: không bán, không nhập nữa, nhưng đơn cũ và sổ kho vẫn tra được. */
    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @Builder.Default
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();

    @PrePersist
    protected void onCreate() {
        this.createdAt = OffsetDateTime.now();
        this.updatedAt = OffsetDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = OffsetDateTime.now();
    }
}

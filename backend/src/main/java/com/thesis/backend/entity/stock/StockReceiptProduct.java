package com.thesis.backend.entity.stock;

import java.math.BigDecimal;
import java.util.UUID;

import com.thesis.backend.entity.product.Product;

import jakarta.persistence.*;
import lombok.*;

/** Một dòng trong phiếu nhập. Mã, tên, đơn vị là bản chụp lúc nhập, giống cách làm ở dòng đơn hàng. */
@Entity
@Table(name = "stock_receipt_product")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockReceiptProduct {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stock_receipt_id", nullable = false, updatable = false, foreignKey = @ForeignKey(name = "fk_stock_receipt_product_receipt"))
    private StockReceipt stockReceipt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false, updatable = false, foreignKey = @ForeignKey(name = "fk_stock_receipt_product_product"))
    private Product product;

    @Column(name = "product_code", nullable = false, updatable = false, length = 64)
    private String productCode;

    @Column(name = "product_name", nullable = false, updatable = false, length = 255)
    private String productName;

    @Column(name = "product_unit_name", nullable = false, updatable = false, length = 50)
    private String productUnitName;

    @Column(name = "quantity", nullable = false, updatable = false, precision = 12, scale = 2)
    private BigDecimal quantity;

    /** Giá nhập của lần này. Lưu phiếu xong, giá nhập của sản phẩm đổi theo số này. */
    @Column(name = "cost_price", nullable = false, updatable = false)
    private Long costPrice;

    @Column(name = "line_total", nullable = false, updatable = false)
    private Long lineTotal;

    @Column(name = "sort_order", nullable = false, updatable = false)
    private Integer sortOrder;
}

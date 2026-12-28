package com.thesis.backend.entity.sale;

import java.math.BigDecimal;
import java.util.UUID;

import com.thesis.backend.entity.product.Product;

import jakarta.persistence.*;
import lombok.*;

/**
 * Một dòng hàng trong đơn.
 *
 * Mã, tên, đơn vị, giá đều là BẢN CHỤP lúc bán. Lý do: tháng sau chủ đổi giá hoặc đổi tên sản phẩm
 * thì đơn cũ và báo cáo tháng này không được đổi theo.
 */
@Entity
@Table(name = "sale_order_product")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SaleOrderProduct {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_order_id", nullable = false, updatable = false, foreignKey = @ForeignKey(name = "fk_sale_order_product_sale_order"))
    private SaleOrder saleOrder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", updatable = false, foreignKey = @ForeignKey(name = "fk_sale_order_product_product"))
    private Product product;

    @Column(name = "product_code", nullable = false, updatable = false, length = 64)
    private String productCode;

    @Column(name = "product_name", nullable = false, updatable = false, length = 255)
    private String productName;

    @Column(name = "product_unit_name", nullable = false, updatable = false, length = 50)
    private String productUnitName;

    /** Giá niêm yết lúc bán (giá ghi trong danh sách sản phẩm). */
    @Column(name = "product_sale_price", nullable = false, updatable = false)
    private Long productSalePrice;

    /** Giá bán THẬT sau khi thương lượng. Thấp hơn giá niêm yết nghĩa là đã bớt cho khách. */
    @Column(name = "product_unit_price", nullable = false, updatable = false)
    private Long productUnitPrice;

    /** Giá nhập lúc bán, để tính lãi. Nhân viên không được gửi con số này. */
    @Column(name = "product_cost_price", nullable = false, updatable = false)
    private Long productCostPrice;

    /** precision = tổng số chữ số, scale = số chữ số sau dấu phẩy: 2,5 m² gạch lưu là 2.50. */
    @Column(name = "product_quantity", nullable = false, updatable = false, precision = 12, scale = 2)
    private BigDecimal productQuantity;

    /** Thành tiền = làm tròn(giá bán thật x số lượng). */
    @Column(name = "line_total", nullable = false, updatable = false)
    private Long lineTotal;

    @Column(name = "sort_order", nullable = false, updatable = false)
    private Integer sortOrder;
}

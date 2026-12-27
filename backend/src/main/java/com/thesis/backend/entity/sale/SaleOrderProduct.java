package com.thesis.backend.entity.sale;

import java.util.UUID;

import com.thesis.backend.entity.product.Product;

import jakarta.persistence.*;
import lombok.*;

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

    @Column(name = "product_sale_price", nullable = false, updatable = false)
    private Long productSalePrice;

    @Column(name = "product_cost_price", nullable = false, updatable = false)
    private Long productCostPrice;

    @Column(name = "product_quantity", nullable = false)
    private Long productQuantity;

    @Builder.Default
    @Column(name = "product_discount", nullable = false)
    private Long productDiscount = 0L;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;
}

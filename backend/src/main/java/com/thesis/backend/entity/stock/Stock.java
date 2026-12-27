package com.thesis.backend.entity.stock;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.thesis.backend.entity.account.Account;
import com.thesis.backend.entity.product.Product;
import com.thesis.backend.entity.sale.SaleOrder;
import com.thesis.backend.entity.shop.Shop;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "stock")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Stock {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shop_id", nullable = false, updatable = false, foreignKey = @ForeignKey(name = "fk_stock_shop"))
    private Shop shop;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false, updatable = false, foreignKey = @ForeignKey(name = "fk_stock_product"))
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false, updatable = false, foreignKey = @ForeignKey(name = "fk_stock_account"))
    private Account account;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sale_order_id", updatable = false, foreignKey = @ForeignKey(name = "fk_stock_sale_order"))
    private SaleOrder saleOrder;

    @Column(name = "amount", nullable = false, updatable = false)
    private Long amount;

    @Column(name = "note", updatable = false, length = 255)
    private String note;

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @PrePersist
    protected void onCreate() {
        this.createdAt = OffsetDateTime.now();
    }
}

package com.thesis.backend.entity.stock;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.thesis.backend.entity.account.Account;
import com.thesis.backend.entity.product.Product;
import com.thesis.backend.entity.sale.SaleOrder;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.shared.enums.EStockType;

import jakarta.persistence.*;
import lombok.*;

/**
 * Một dòng SỔ KHO: tồn của một sản phẩm thay đổi bao nhiêu, vì sao, ai làm, lúc nào.
 *
 * Tồn hiện tại = cộng cột amount của tất cả các dòng. Không có chỗ nào khác lưu tồn, nên không có chuyện hai số lệch nhau.
 * Mọi cột đều updatable = false, và database có trigger chặn UPDATE, DELETE: sổ chỉ được viết thêm dòng.
 */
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

    /** Số thứ tự dòng, do database tự đánh. insertable = false nghĩa là code không được gửi số này lên. */
    @Column(name = "seq", insertable = false, updatable = false)
    private Long seq;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shop_id", nullable = false, updatable = false, foreignKey = @ForeignKey(name = "fk_stock_shop"))
    private Shop shop;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false, updatable = false, foreignKey = @ForeignKey(name = "fk_stock_product"))
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false, updatable = false, foreignKey = @ForeignKey(name = "fk_stock_account"))
    private Account account;

    /** Đơn hàng gây ra dòng này (loại bán hàng và huỷ đơn), các loại khác để trống. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sale_order_id", updatable = false, foreignKey = @ForeignKey(name = "fk_stock_sale_order"))
    private SaleOrder saleOrder;

    /** Phiếu nhập gây ra dòng này (loại nhập hàng), các loại khác để trống. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stock_receipt_id", updatable = false, foreignKey = @ForeignKey(name = "fk_stock_stock_receipt"))
    private StockReceipt stockReceipt;

    @Column(name = "type", nullable = false, updatable = false, columnDefinition = "INTEGER")
    private EStockType type;

    /** Số thay đổi: âm là trừ, dương là cộng. */
    @Column(name = "amount", nullable = false, updatable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    /** Tồn SAU dòng này. Đọc từ trên xuống là biết lúc đó còn bao nhiêu, khỏi phải cộng lại. */
    @Column(name = "balance", nullable = false, updatable = false, precision = 14, scale = 2)
    private BigDecimal balance;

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

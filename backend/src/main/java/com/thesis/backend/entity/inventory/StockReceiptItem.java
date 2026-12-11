package com.thesis.backend.entity.inventory;

import com.thesis.backend.entity.catalog.Product;
import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * ENTITY "Dòng hàng của phiếu nhập" – bảng stock_receipt_item.
 * Ví dụ: Ống PPR D20 – số lượng 50 – giá nhập 32.000đ – thành tiền 1.600.000đ.
 */
@Entity
@Table(name = "stock_receipt_item")
@Getter
@Setter
@NoArgsConstructor
public class StockReceiptItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Phiếu chứa dòng này – cột khoá ngoại receipt_id. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receipt_id")
    private StockReceipt receipt;

    /** Sản phẩm nhập. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    /** Số lượng nhập (> 0). */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal quantity;

    /** Giá nhập của lần này. */
    @Column(nullable = false, precision = 15, scale = 0)
    private BigDecimal costPrice;

    /** Thành tiền = số lượng × giá nhập (đã làm tròn). */
    @Column(nullable = false, precision = 15, scale = 0)
    private BigDecimal lineTotal;
}

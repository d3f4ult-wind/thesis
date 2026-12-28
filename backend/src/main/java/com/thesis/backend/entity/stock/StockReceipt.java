package com.thesis.backend.entity.stock;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.thesis.backend.entity.account.Account;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.entity.supplier.Supplier;
import com.thesis.backend.shared.entity.HasCode;

import jakarta.persistence.*;
import lombok.*;

/**
 * Một phiếu nhập hàng: một lần nhà phân phối chở hàng tới, có thể nhiều món.
 * Lưu xong là không sửa được. Nhập sai thì chủ dùng kiểm kê để chỉnh lại tồn.
 */
@Entity
@Table(name = "stock_receipt")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockReceipt implements HasCode {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shop_id", nullable = false, updatable = false, foreignKey = @ForeignKey(name = "fk_stock_receipt_shop"))
    private Shop shop;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false, updatable = false, foreignKey = @ForeignKey(name = "fk_stock_receipt_account"))
    private Account account;

    /** Được để trống: mua lẻ ngoài chợ thì không có nhà phân phối. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id", updatable = false, foreignKey = @ForeignKey(name = "fk_stock_receipt_supplier"))
    private Supplier supplier;

    @Column(name = "code", nullable = false, updatable = false, length = 64)
    private String code;

    @Column(name = "total_amount", nullable = false, updatable = false)
    private Long totalAmount;

    @Column(name = "note", updatable = false, length = 255)
    private String note;

    /** Mã của phiếu đang gõ, bấm Lưu mấy lần cũng chỉ ra một phiếu. */
    @Column(name = "client_request_id", updatable = false)
    private UUID clientRequestId;

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @PrePersist
    protected void onCreate() {
        this.createdAt = OffsetDateTime.now();
    }
}

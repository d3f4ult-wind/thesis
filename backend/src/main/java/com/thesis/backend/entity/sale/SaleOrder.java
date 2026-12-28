package com.thesis.backend.entity.sale;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.thesis.backend.entity.account.Account;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.shared.entity.HasCode;
import com.thesis.backend.shared.enums.EPaymentMethod;
import com.thesis.backend.shared.enums.EPaymentStatus;
import com.thesis.backend.shared.enums.ESaleOrderStatus;

import jakarta.persistence.*;
import lombok.*;

/**
 * Một đơn hàng đã lưu, nghĩa là đã bán và đã trừ kho.
 *
 * Các cột để "updatable = false" là không ai sửa được sau khi lưu, kể cả lập trình viên lỡ tay gọi set...:
 * JPA (thư viện nối Java với database) bỏ cột đó ra khỏi câu UPDATE.
 * Sau khi lưu, đơn chỉ đổi ở hai việc: thu nợ (paidAmount, note) và huỷ (status, cancelledAt, cancelReason).
 *
 * Cú pháp Lombok: @Getter, @Setter tự sinh hàm get/set; @Builder cho viết SaleOrder.builder().code("DH000001").build().
 */
@Entity
@Table(name = "sale_order")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SaleOrder implements HasCode {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shop_id", nullable = false, updatable = false, foreignKey = @ForeignKey(name = "fk_sale_order_shop"))
    private Shop shop;

    /** Người bán = người đang đăng nhập lúc bấm Lưu. Giao diện không được gửi người bán lên. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false, updatable = false, foreignKey = @ForeignKey(name = "fk_sale_order_account"))
    private Account account;

    @Column(name = "code", nullable = false, updatable = false, length = 64)
    private String code;

    @Builder.Default
    @Column(name = "status", nullable = false, columnDefinition = "INTEGER")
    private ESaleOrderStatus status = ESaleOrderStatus.COMPLETED;

    @Column(name = "customer_name", updatable = false, length = 100)
    private String customerName;

    @Column(name = "customer_phone", updatable = false, length = 20)
    private String customerPhone;

    @Builder.Default
    @Column(name = "payment_method", nullable = false, updatable = false, columnDefinition = "INTEGER")
    private EPaymentMethod paymentMethod = EPaymentMethod.CASH;

    /** Tổng tiền hàng: cộng thành tiền của các dòng, chưa trừ giảm giá. */
    @Column(name = "goods_total", nullable = false, updatable = false)
    private Long goodsTotal;

    /** Giảm giá trên cả đơn, từ 0 tới đúng bằng tổng tiền hàng. */
    @Builder.Default
    @Column(name = "discount", nullable = false, updatable = false)
    private Long discount = 0L;

    /** Tổng đơn = tiền hàng - giảm giá. Đây là doanh thu của đơn, kể cả khi khách còn nợ. */
    @Column(name = "total_amount", nullable = false, updatable = false)
    private Long totalAmount;

    /** TỔNG số tiền khách đã đưa tính tới giờ, không phải số của lần trả gần nhất. */
    @Column(name = "paid_amount", nullable = false)
    private Long paidAmount;

    @Column(name = "note", length = 255)
    private String note;

    /** Mã ngẫu nhiên của giỏ hàng. Bấm Lưu nhiều lần (mạng chập chờn) cũng chỉ ra một đơn. */
    @Column(name = "client_request_id", updatable = false)
    private UUID clientRequestId;

    @Column(name = "cancelled_at")
    private OffsetDateTime cancelledAt;

    @Column(name = "cancel_reason", length = 255)
    private String cancelReason;

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @Builder.Default
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();

    /** Trả đủ, còn nợ hay chưa trả: tính từ hai con số, không lưu riêng nên không bao giờ lệch. */
    public EPaymentStatus getPaymentStatus() {
        return EPaymentStatus.of(paidAmount, totalAmount);
    }

    /** Chạy ngay trước câu INSERT. Giờ bán luôn là giờ máy chủ, người bán không ghi lùi ngày được. */
    @PrePersist
    protected void onCreate() {
        this.createdAt = OffsetDateTime.now();
        this.updatedAt = this.createdAt;
    }

    /** Chạy ngay trước câu UPDATE. */
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = OffsetDateTime.now();
    }
}

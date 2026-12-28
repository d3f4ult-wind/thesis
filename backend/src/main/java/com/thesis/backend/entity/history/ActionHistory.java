package com.thesis.backend.entity.history;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.thesis.backend.entity.account.Account;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.shared.enums.ETypeReference;

import jakarta.persistence.*;
import lombok.*;

/**
 * Một dòng nhật ký thao tác: ai làm gì, lúc nào, đổi từ bao nhiêu thành bao nhiêu.
 * Database chặn sửa và xoá bảng này (V0016), nên thiếu tiền hay lệch kho là tra ra được người làm.
 */
@Entity
@Table(name = "action_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActionHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /** Để trống khi việc không thuộc cửa hàng nào, ví dụ tạo tài khoản. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shop_id", updatable = false, foreignKey = @ForeignKey(name = "fk_action_history_shop"))
    private Shop shop;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false, updatable = false, foreignKey = @ForeignKey(name = "fk_action_history_account"))
    private Account account;

    /** Tên người làm LÚC ĐÓ. Sau này đổi tên tài khoản thì dòng cũ vẫn giữ tên cũ. */
    @Column(name = "account_name", nullable = false, updatable = false, length = 100)
    private String accountName;

    /** Đơn hàng, sản phẩm, phiếu nhập hay tài khoản mà dòng này nói tới. Nhờ nó xem được lịch sử của riêng một đơn. */
    @Column(name = "reference_id", updatable = false)
    private UUID referenceId;

    @Column(name = "type", nullable = false, updatable = false, columnDefinition = "INTEGER")
    private ETypeReference type;

    @Column(name = "action", nullable = false, updatable = false, columnDefinition = "TEXT")
    private String action;

    @Column(name = "detail", nullable = false, updatable = false, columnDefinition = "TEXT")
    private String detail;

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @PrePersist
    protected void onCreate() {
        this.createdAt = OffsetDateTime.now();
    }
}

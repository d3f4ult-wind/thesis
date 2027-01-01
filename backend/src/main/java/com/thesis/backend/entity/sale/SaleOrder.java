package com.thesis.backend.entity.sale;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.thesis.backend.entity.account.Account;
import com.thesis.backend.entity.customer.Customer;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.shared.entity.HasCode;
import com.thesis.backend.shared.enums.ESaleOrderStatus;

import jakarta.persistence.*;
import lombok.*;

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

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false, updatable = false, foreignKey = @ForeignKey(name = "fk_sale_order_account"))
    private Account account;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", foreignKey = @ForeignKey(name = "fk_sale_order_customer"))
    private Customer customer;

    @Column(name = "code", nullable = false, updatable = false, length = 64)
    private String code;

    @Builder.Default
    @Column(name = "status", nullable = false, columnDefinition = "INTEGER")
    private ESaleOrderStatus status = ESaleOrderStatus.PENDING;

    @Builder.Default
    @Column(name = "discount", nullable = false)
    private Long discount = 0L;

    @Column(name = "paid_amount", nullable = false)
    private Long paidAmount;

    @Builder.Default
    @Column(name = "debt_amount", nullable = false)
    private Long debtAmount = 0L;

    @Column(name = "note", length = 255)
    private String note;

    @Builder.Default
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @Builder.Default
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = OffsetDateTime.now();
        }
        this.updatedAt = OffsetDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = OffsetDateTime.now();
    }
}

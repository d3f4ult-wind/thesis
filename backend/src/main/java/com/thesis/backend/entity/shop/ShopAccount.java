package com.thesis.backend.entity.shop;

import java.time.OffsetDateTime;

import com.thesis.backend.entity.account.Account;

import jakarta.persistence.*;
import lombok.*;

/** Ai làm ở cửa hàng nào, với vai trò gì. Một người có thể làm ở nhiều cửa hàng. */
@Entity
@Table(name = "shop_account")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShopAccount {
    @EmbeddedId
    private ShopAccountId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", insertable = false, updatable = false, foreignKey = @ForeignKey(name = "fk_shop_account_account"))
    private Account account;

    @Column(name = "role_code", nullable = false, length = 32)
    private String roleCode;

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @Builder.Default
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();

    @PrePersist
    protected void onCreate() {
        this.createdAt = OffsetDateTime.now();
        this.updatedAt = OffsetDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = OffsetDateTime.now();
    }
}

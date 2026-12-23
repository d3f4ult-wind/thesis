package com.thesis.backend.entity.history;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.thesis.backend.entity.account.Account;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.shared.enums.ETypeReference;

import jakarta.persistence.*;
import lombok.*;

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

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shop_id", nullable = false, updatable = false, foreignKey = @ForeignKey(name = "fk_action_history_shop"))
    private Shop shop;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false, updatable = false, foreignKey = @ForeignKey(name = "fk_action_history_account"))
    private Account account;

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

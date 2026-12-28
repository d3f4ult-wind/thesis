package com.thesis.backend.repository.shop;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.thesis.backend.entity.account.Account;
import com.thesis.backend.entity.shop.ShopAccount;
import com.thesis.backend.entity.shop.ShopAccountId;

/** Đọc ghi danh sách người làm của cửa hàng. */
public interface ShopAccountRepository extends JpaRepository<ShopAccount, ShopAccountId> {
    @EntityGraph(attributePaths = "account")
    List<ShopAccount> findByIdShopIdOrderByCreatedAt(UUID shopId);

    /** Những người có thể đổi sang bằng mã PIN: làm cùng cửa hàng, đang hoạt động, đã đặt PIN, không phải quản trị viên. */
    @Query("""
            SELECT DISTINCT a FROM ShopAccount sa JOIN sa.account a
            WHERE a.isActive = TRUE AND a.isAdmin = FALSE AND a.pinHashed IS NOT NULL
              AND sa.id.shopId IN (SELECT me.id.shopId FROM ShopAccount me WHERE me.id.accountId = :accountId)
            ORDER BY a.name
            """)
    List<Account> findSwitchable(@Param("accountId") UUID accountId);

    boolean existsByIdAccountId(UUID accountId);

    List<ShopAccount> findByIdAccountIdAndIdShopIdIn(UUID accountId, Collection<UUID> shopIds);
}

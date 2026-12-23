package com.thesis.backend.repository.shop;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.thesis.backend.entity.shop.ShopAccount;
import com.thesis.backend.entity.shop.ShopAccountId;

public interface ShopAccountRepository extends JpaRepository<ShopAccount, ShopAccountId> {
    @EntityGraph(attributePaths = "account")
    List<ShopAccount> findByIdShopIdOrderByCreatedAt(UUID shopId);

    List<ShopAccount> findByIdAccountIdAndIdShopIdIn(UUID accountId, Collection<UUID> shopIds);
}

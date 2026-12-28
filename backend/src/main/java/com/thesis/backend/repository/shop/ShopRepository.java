package com.thesis.backend.repository.shop;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.thesis.backend.entity.shop.Shop;

/** Đọc ghi cửa hàng, và hỏi "người này có quyền gì ở cửa hàng này". */
public interface ShopRepository extends JpaRepository<Shop, UUID>, JpaSpecificationExecutor<Shop> {
    @Query("SELECT sa.roleCode FROM ShopAccount sa WHERE sa.id.shopId = :shopId AND sa.id.accountId = :accountId")
    Optional<String> findRoleCode(@Param("shopId") UUID shopId, @Param("accountId") UUID accountId);

    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM Shop e WHERE e.id = :id")
    void deleteDirectly(@Param("id") UUID id);
}

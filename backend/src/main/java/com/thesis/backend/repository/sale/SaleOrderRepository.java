package com.thesis.backend.repository.sale;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.thesis.backend.entity.sale.SaleOrder;

import jakarta.persistence.LockModeType;

public interface SaleOrderRepository extends JpaRepository<SaleOrder, UUID>, JpaSpecificationExecutor<SaleOrder> {
    @Override
    @EntityGraph(attributePaths = { "account", "customer" })
    Page<SaleOrder> findAll(Specification<SaleOrder> specification, Pageable pageable);

    @EntityGraph(attributePaths = { "account", "customer" })
    Optional<SaleOrder> findByIdAndShopId(UUID id, UUID shopId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM SaleOrder o WHERE o.id IN :ids AND o.shop.id = :shopId ORDER BY o.id")
    List<SaleOrder> findAllForUpdate(@Param("ids") Collection<UUID> ids, @Param("shopId") UUID shopId);

    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM SaleOrder e WHERE e.id IN :ids")
    void deleteAllDirectly(@Param("ids") Collection<UUID> ids);
}

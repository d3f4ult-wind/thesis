package com.thesis.backend.repository.money;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.thesis.backend.entity.money.Money;

import jakarta.persistence.LockModeType;

public interface MoneyRepository extends JpaRepository<Money, UUID>, JpaSpecificationExecutor<Money> {
    @Override
    @EntityGraph(attributePaths = { "account", "saleOrder" })
    Page<Money> findAll(Specification<Money> specification, Pageable pageable);

    List<Money> findBySaleOrderIdIn(Collection<UUID> saleOrderIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM Money m WHERE m.id IN :ids AND m.shop.id = :shopId ORDER BY m.id")
    List<Money> findAllForUpdate(@Param("ids") Collection<UUID> ids, @Param("shopId") UUID shopId);

    @Query("SELECT COALESCE(SUM(m.amount), 0) FROM Money m WHERE m.customer.id = :customerId")
    long getDebt(@Param("customerId") UUID customerId);
}

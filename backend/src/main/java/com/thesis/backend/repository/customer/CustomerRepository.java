package com.thesis.backend.repository.customer;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.thesis.backend.entity.customer.Customer;

import jakarta.persistence.LockModeType;

public interface CustomerRepository extends JpaRepository<Customer, UUID>, JpaSpecificationExecutor<Customer> {
    interface OrderTotal {
        Long getOrderCount();

        Long getRevenue();
    }

    Optional<Customer> findByIdAndShopId(UUID id, UUID shopId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Customer c WHERE c.id = :id AND c.shop.id = :shopId")
    Optional<Customer> findForUpdate(@Param("id") UUID id, @Param("shopId") UUID shopId);

    @Query(value = """
            SELECT COUNT(*) AS "orderCount", CAST(COALESCE(SUM(o.paid_amount), 0) AS BIGINT) AS "revenue"
            FROM sale_order o
            WHERE o.customer_id = :customerId AND o.status = 1
            """, nativeQuery = true)
    OrderTotal getOrderTotal(@Param("customerId") UUID customerId);

    List<Customer> findByIdInAndShopId(Collection<UUID> ids, UUID shopId);

    boolean existsByShopIdAndCode(UUID shopId, String code);

    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM Customer e WHERE e.id IN :ids")
    void deleteAllDirectly(@Param("ids") Collection<UUID> ids);
}

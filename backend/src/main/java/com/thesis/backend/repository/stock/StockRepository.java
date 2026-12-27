package com.thesis.backend.repository.stock;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.thesis.backend.entity.stock.Stock;

public interface StockRepository extends JpaRepository<Stock, UUID>, JpaSpecificationExecutor<Stock> {
    interface ProductStock {
        UUID getProductId();

        Long getStock();
    }

    @Override
    @EntityGraph(attributePaths = { "product", "account" })
    Page<Stock> findAll(Specification<Stock> specification, Pageable pageable);

    List<Stock> findByIdInAndShopIdOrderByCreatedAt(Collection<UUID> ids, UUID shopId);

    List<Stock> findBySaleOrderIdInOrderByCreatedAt(Collection<UUID> saleOrderIds);

    @Query("SELECT s.product.id FROM Stock s WHERE s.saleOrder.id IN :saleOrderIds")
    Set<UUID> findProductIdsBySaleOrderIds(@Param("saleOrderIds") Collection<UUID> saleOrderIds);

    @Query("SELECT s.product.id AS productId, SUM(s.amount) AS stock FROM Stock s WHERE s.product.id IN :productIds GROUP BY s.product.id")
    List<ProductStock> sumByProductIds(@Param("productIds") Collection<UUID> productIds);

    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM Stock e WHERE e.id IN :ids")
    int deleteAllDirectly(@Param("ids") Collection<UUID> ids);
}

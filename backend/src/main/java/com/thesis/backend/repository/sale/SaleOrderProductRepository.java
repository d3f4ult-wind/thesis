package com.thesis.backend.repository.sale;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.thesis.backend.entity.sale.SaleOrderProduct;

public interface SaleOrderProductRepository extends JpaRepository<SaleOrderProduct, UUID> {
    List<SaleOrderProduct> findBySaleOrderIdInOrderBySortOrder(Collection<UUID> saleOrderIds);

    @Query("SELECT p.product.id FROM SaleOrderProduct p WHERE p.saleOrder.id IN :saleOrderIds AND p.product.id IS NOT NULL")
    Set<UUID> findProductIds(@Param("saleOrderIds") Collection<UUID> saleOrderIds);
}

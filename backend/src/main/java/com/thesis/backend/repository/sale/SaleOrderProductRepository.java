package com.thesis.backend.repository.sale;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.thesis.backend.entity.sale.SaleOrderProduct;

/** Các câu truy vấn trên bảng dòng đơn hàng. */
public interface SaleOrderProductRepository extends JpaRepository<SaleOrderProduct, UUID> {
    List<SaleOrderProduct> findBySaleOrderIdInOrderBySortOrder(Collection<UUID> saleOrderIds);
}

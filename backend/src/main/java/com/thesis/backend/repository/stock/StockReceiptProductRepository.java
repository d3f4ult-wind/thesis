package com.thesis.backend.repository.stock;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.thesis.backend.entity.stock.StockReceiptProduct;

/** Các câu truy vấn trên bảng dòng phiếu nhập. */
public interface StockReceiptProductRepository extends JpaRepository<StockReceiptProduct, UUID> {
    List<StockReceiptProduct> findByStockReceiptIdInOrderBySortOrder(Collection<UUID> stockReceiptIds);
}

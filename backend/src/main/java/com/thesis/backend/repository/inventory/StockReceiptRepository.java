package com.thesis.backend.repository.inventory;

import com.thesis.backend.entity.inventory.StockReceipt;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** REPOSITORY phiếu nhập. Chỉ module inventory dùng. */
public interface StockReceiptRepository extends JpaRepository<StockReceipt, Long> {

    /** 50 phiếu nhập gần nhất (LIMIT 50, ORDER BY receipt_date DESC). */
    List<StockReceipt> findTop50ByOrderByReceiptDateDesc();
}

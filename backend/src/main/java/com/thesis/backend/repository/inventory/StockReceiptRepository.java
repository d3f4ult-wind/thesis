package com.thesis.backend.repository.inventory;

import com.thesis.backend.entity.inventory.StockReceipt;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** REPOSITORY phiếu nhập. Chỉ module inventory dùng. */
public interface StockReceiptRepository extends JpaRepository<StockReceipt, Long> {

    /** 50 phiếu nhập gần nhất (LIMIT 50, ORDER BY receipt_date DESC). */
    List<StockReceipt> findTop50ByOrderByReceiptDateDesc();

    /**
     * Tìm phiếu theo mã lần bấm lưu (25/12/2026) – phiếu đã lưu ở lần bấm trước, nếu có.
     * Spring tự hiểu tên hàm thành câu "where client_request_id = ?".
     */
    Optional<StockReceipt> findByClientRequestId(String clientRequestId);
}

package com.thesis.backend.dto.inventory.response;

import com.thesis.backend.entity.inventory.StockReceipt;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

// Tách từ InventoryDtos của dự án gốc (REFACTOR.md R02).
/** Phiếu nhập trả về (tóm tắt, không kèm từng dòng). */
public record ReceiptResponse(Long id, String code, LocalDateTime receiptDate,
                              String supplierName, BigDecimal totalAmount, int itemCount) {
    /** Đổi entity -> DTO. Gọi trong transaction (supplier, items là LAZY). */
    public static ReceiptResponse from(StockReceipt r) {
        return new ReceiptResponse(r.getId(), r.getCode(), r.getReceiptDate(),
                r.getSupplier() == null ? null : r.getSupplier().getName(),
                r.getTotalAmount(), r.getItems().size());
    }
}

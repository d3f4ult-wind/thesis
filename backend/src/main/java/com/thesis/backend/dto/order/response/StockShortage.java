package com.thesis.backend.dto.order.response;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Tách từ OrderDtos của dự án gốc (REFACTOR.md R02).
/**
 * Một sản phẩm bị thiếu hàng – nằm trong "details" của lỗi INSUFFICIENT_STOCK.
 * Ví dụ: {"productId":25,"productName":"Bình nóng lạnh 30L","requested":1,"available":0}
 */
public record StockShortage(Long productId, String productName, BigDecimal requested, BigDecimal available) {
}

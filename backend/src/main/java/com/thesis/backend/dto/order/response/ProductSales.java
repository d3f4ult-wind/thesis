package com.thesis.backend.dto.order.response;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Tách từ OrderDtos của dự án gốc (REFACTOR.md R02).
/**
 * Doanh số một sản phẩm trong kỳ – "API nội bộ" cho báo cáo hàng bán chạy (D13).
 *
 * @param quantitySold tổng số lượng bán
 * @param revenue      tổng thành tiền (chưa trừ giảm giá tổng đơn)
 * @param orderCount   số đơn có sản phẩm này
 */
public record ProductSales(Long productId, String productName, String unit,
                           BigDecimal quantitySold, BigDecimal revenue, long orderCount) {
}

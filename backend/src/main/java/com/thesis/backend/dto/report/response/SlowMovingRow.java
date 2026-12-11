package com.thesis.backend.dto.report.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Tách từ ReportDtos của dự án gốc (REFACTOR.md R02).
/**
 * Một sản phẩm bán chậm: còn tồn nhưng không bán được trong N ngày gần nhất (hoặc chưa bán lần nào).
 *
 * @param stockValue        tiền vốn đang "nằm" trong kho = tồn × giá nhập
 * @param lastSoldAt        lần bán gần nhất; null = chưa bán lần nào
 * @param daysSinceLastSale số ngày từ lần bán gần nhất; null = chưa bán lần nào
 */
public record SlowMovingRow(Long productId, String code, String name, String categoryName, String unit,
                            BigDecimal stockQty, BigDecimal costPrice, BigDecimal stockValue,
                            LocalDateTime lastSoldAt, Long daysSinceLastSale) {
}

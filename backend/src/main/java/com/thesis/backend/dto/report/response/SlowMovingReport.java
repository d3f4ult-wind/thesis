package com.thesis.backend.dto.report.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Tách từ ReportDtos của dự án gốc (REFACTOR.md R02).
/**
 * Báo cáo hàng bán chậm.
 *
 * @param days            ngưỡng số ngày không bán (mặc định 30 – app.report.slow-moving-days)
 * @param totalStockValue tổng vốn đọng trong các sản phẩm bán chậm
 */
public record SlowMovingReport(int days, LocalDate asOf, List<SlowMovingRow> rows, BigDecimal totalStockValue) {
}

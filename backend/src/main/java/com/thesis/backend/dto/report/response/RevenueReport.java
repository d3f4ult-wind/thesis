package com.thesis.backend.dto.report.response;

import com.thesis.backend.dto.report.request.GroupBy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Tách từ ReportDtos của dự án gốc (REFACTOR.md R02).
/** Toàn bộ báo cáo doanh thu: các dòng + dòng tổng. */
public record RevenueReport(LocalDate from, LocalDate to, GroupBy groupBy,
                            List<RevenueRow> rows, long totalOrders, BigDecimal totalRevenue) {
}

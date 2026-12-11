package com.thesis.backend.dto.report.response;

import com.thesis.backend.dto.report.request.GroupBy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Tách từ ReportDtos của dự án gốc (REFACTOR.md R02).
/** Báo cáo lợi nhuận gộp: các dòng + dòng tổng. */
public record ProfitReport(LocalDate from, LocalDate to, GroupBy groupBy, List<ProfitRow> rows,
                           BigDecimal totalRevenue, BigDecimal totalCost, BigDecimal totalGrossProfit,
                           BigDecimal marginPercent) {
}

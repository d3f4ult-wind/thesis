package com.thesis.backend.dto.report.response;

import com.thesis.backend.dto.order.request.SalesRankBy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Tách từ ReportDtos của dự án gốc (REFACTOR.md R02).
/** Báo cáo hàng bán chạy trong kỳ. */
public record BestSellersReport(LocalDate from, LocalDate to, SalesRankBy rankBy, List<BestSellerRow> rows) {
}

package com.thesis.backend.dto.report.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Tách từ ReportDtos của dự án gốc (REFACTOR.md R02).
/**
 * Một dòng lợi nhuận gộp theo kỳ.
 *
 * @param revenue       doanh thu (đã trừ giảm giá) của các đơn hoàn thành
 * @param cost          giá vốn = Σ (giá nhập lúc bán × số lượng)
 * @param grossProfit   lợi nhuận gộp = doanh thu − giá vốn
 * @param marginPercent tỷ suất lợi nhuận gộp (%) = lợi nhuận / doanh thu × 100, làm tròn 1 chữ số; 0 nếu doanh thu = 0
 */
public record ProfitRow(LocalDate periodStart, String label, BigDecimal revenue, BigDecimal cost,
                        BigDecimal grossProfit, BigDecimal marginPercent) {
}

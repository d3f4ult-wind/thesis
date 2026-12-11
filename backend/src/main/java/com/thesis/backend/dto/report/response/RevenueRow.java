package com.thesis.backend.dto.report.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Tách từ ReportDtos của dự án gốc (REFACTOR.md R02).
/**
 * Một dòng báo cáo doanh thu.
 * Ví dụ (gộp theo tuần): periodStart 2026-11-16, label "Tuần 16/11 – 22/11", 3 đơn, 1.500.000đ.
 *
 * @param periodStart ngày đầu kỳ (dùng để sắp xếp / vẽ biểu đồ)
 * @param label       nhãn tiếng Việt để hiển thị
 */
public record RevenueRow(LocalDate periodStart, String label, long orderCount, BigDecimal revenue) {
}

package com.thesis.backend.dto.report.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Tách từ ReportDtos của dự án gốc (REFACTOR.md R02).
/**
 * Một sản phẩm trong bảng xếp hạng bán chạy.
 * Ví dụ: hạng 1 – Ống PPR D20 – "cây" – bán 85 – 3.825.000đ – có mặt trong 31 đơn.
 *
 * @param revenue tổng thành tiền các dòng đơn (chưa trừ giảm giá trên tổng đơn)
 */
public record BestSellerRow(int rank, Long productId, String productName, String unit,
                            BigDecimal quantitySold, BigDecimal revenue, long orderCount) {
}

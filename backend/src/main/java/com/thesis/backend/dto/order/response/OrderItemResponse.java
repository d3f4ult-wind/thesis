package com.thesis.backend.dto.order.response;

import com.thesis.backend.entity.order.SalesOrderItem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Tách từ OrderDtos của dự án gốc (REFACTOR.md R02).
/** Một món trong đơn trả về. */
public record OrderItemResponse(Long productId, String productName, String unit, BigDecimal quantity,
                                BigDecimal listPrice, BigDecimal unitPrice, BigDecimal lineTotal) {
    public static OrderItemResponse from(SalesOrderItem i) {
        return new OrderItemResponse(i.getProduct().getId(), i.getProductName(), i.getUnit(), i.getQuantity(),
                i.getListPrice(), i.getUnitPrice(), i.getLineTotal());
    }
}

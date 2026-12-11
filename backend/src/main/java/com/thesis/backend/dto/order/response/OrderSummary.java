package com.thesis.backend.dto.order.response;

import com.thesis.backend.entity.order.OrderStatus;
import com.thesis.backend.entity.order.PaymentMethod;
import com.thesis.backend.entity.order.PaymentStatus;
import com.thesis.backend.entity.order.SalesOrder;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Tách từ OrderDtos của dự án gốc (REFACTOR.md R02).
/** Một dòng trong danh sách lịch sử đơn (không kèm món, cho nhẹ). */
public record OrderSummary(Long id, String code, LocalDateTime orderDate, String sellerName,
                           String customerName, BigDecimal totalAmount, BigDecimal paidAmount,
                           PaymentMethod paymentMethod, PaymentStatus paymentStatus, OrderStatus status) {
    public static OrderSummary from(SalesOrder o) {
        return new OrderSummary(o.getId(), o.getCode(), o.getOrderDate(), o.getSeller().getName(),
                o.getCustomerName(), o.getTotalAmount(), o.getPaidAmount(),
                o.getPaymentMethod(), o.getPaymentStatus(), o.getStatus());
    }
}

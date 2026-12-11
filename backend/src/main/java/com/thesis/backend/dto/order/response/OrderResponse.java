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
/** Đơn hàng đầy đủ (kèm món) – trả về khi xác nhận đơn, xem chi tiết, thu nợ, huỷ. */
public record OrderResponse(Long id, String code, LocalDateTime orderDate, Long sellerId, String sellerName,
                            String customerName, String customerPhone,
                            BigDecimal subtotal, BigDecimal discountAmount, BigDecimal totalAmount,
                            PaymentMethod paymentMethod, PaymentStatus paymentStatus, BigDecimal paidAmount,
                            BigDecimal remainingAmount, String note, OrderStatus status,
                            List<OrderItemResponse> items) {
    /** Gọi trong transaction (seller, items là LAZY). */
    public static OrderResponse from(SalesOrder o) {
        return new OrderResponse(o.getId(), o.getCode(), o.getOrderDate(),
                o.getSeller().getId(), o.getSeller().getName(),
                o.getCustomerName(), o.getCustomerPhone(),
                o.getSubtotal(), o.getDiscountAmount(), o.getTotalAmount(),
                o.getPaymentMethod(), o.getPaymentStatus(), o.getPaidAmount(),
                // Còn nợ = tổng − đã trả; .max(ZERO) để không bao giờ âm.
                o.getTotalAmount().subtract(o.getPaidAmount()).max(BigDecimal.ZERO),
                o.getNote(), o.getStatus(),
                o.getItems().stream().map(OrderItemResponse::from).toList());
    }
}

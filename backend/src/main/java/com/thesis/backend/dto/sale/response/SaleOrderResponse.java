package com.thesis.backend.dto.sale.response;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.enums.EPaymentMethod;
import com.thesis.backend.shared.enums.EPaymentStatus;
import com.thesis.backend.shared.enums.ESaleOrderStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Đơn hàng trả về cho giao diện. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SaleOrderResponse {
    @JsonProperty("id")
    private UUID id;

    @JsonProperty("code")
    private String code;

    @JsonProperty("status")
    private ESaleOrderStatus status;

    /** Máy tự tính từ paid_amount và total_amount. */
    @JsonProperty("payment_status")
    private EPaymentStatus paymentStatus;

    @JsonProperty("payment_method")
    private EPaymentMethod paymentMethod;

    @JsonProperty("customer_name")
    private String customerName;

    @JsonProperty("customer_phone")
    private String customerPhone;

    @JsonProperty("goods_total")
    private Long goodsTotal;

    @JsonProperty("discount")
    private Long discount;

    @JsonProperty("total_amount")
    private Long totalAmount;

    @JsonProperty("paid_amount")
    private Long paidAmount;

    @JsonProperty("note")
    private String note;

    /** Người bán. */
    @JsonProperty("account_name")
    private String accountName;

    @JsonProperty("account_phone")
    private String accountPhone;

    @JsonProperty("products")
    private List<SaleOrderProductResponse> products;

    @JsonProperty("cancelled_at")
    private OffsetDateTime cancelledAt;

    @JsonProperty("cancel_reason")
    private String cancelReason;

    @JsonProperty("created_at")
    private OffsetDateTime createdAt;

    @JsonProperty("updated_at")
    private OffsetDateTime updatedAt;
}

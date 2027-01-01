package com.thesis.backend.dto.sale.response;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.enums.ESaleOrderStatus;

import lombok.*;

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

    @JsonProperty("discount")
    private Long discount;

    @JsonProperty("paid_amount")
    private Long paidAmount;

    @JsonProperty("debt_amount")
    private Long debtAmount;

    @JsonProperty("customer_id")
    private UUID customerId;

    @JsonProperty("customer_code")
    private String customerCode;

    @JsonProperty("customer_name")
    private String customerName;

    @JsonProperty("note")
    private String note;

    @JsonProperty("account_name")
    private String accountName;

    @JsonProperty("account_phone")
    private String accountPhone;

    @JsonProperty("products")
    private List<SaleOrderProductResponse> products;

    @JsonProperty("created_at")
    private OffsetDateTime createdAt;

    @JsonProperty("updated_at")
    private OffsetDateTime updatedAt;
}

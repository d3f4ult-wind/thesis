package com.thesis.backend.dto.money.response;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MoneyResponse {
    @JsonProperty("id")
    private UUID id;

    @JsonProperty("customer_id")
    private UUID customerId;

    @JsonProperty("sale_order_id")
    private UUID saleOrderId;

    @JsonProperty("sale_order_code")
    private String saleOrderCode;

    @JsonProperty("account_name")
    private String accountName;

    @JsonProperty("account_phone")
    private String accountPhone;

    @JsonProperty("amount")
    private Long amount;

    @JsonProperty("created_at")
    private OffsetDateTime createdAt;
}

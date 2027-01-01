package com.thesis.backend.dto.stock.response;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StockHistoryResponse {
    @JsonProperty("id")
    private UUID id;

    @JsonProperty("sale_order_id")
    private UUID saleOrderId;

    @JsonProperty("product_id")
    private UUID productId;

    @JsonProperty("product_code")
    private String productCode;

    @JsonProperty("product_name")
    private String productName;

    @JsonProperty("account_name")
    private String accountName;

    @JsonProperty("account_phone")
    private String accountPhone;

    @JsonProperty("amount")
    private Long amount;

    @JsonProperty("note")
    private String note;

    @JsonProperty("created_at")
    private OffsetDateTime createdAt;
}

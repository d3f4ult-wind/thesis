package com.thesis.backend.dto.stock.response;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.enums.EStockType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Một dòng sổ kho trả về cho giao diện: vì sao tồn đổi, đổi bao nhiêu, còn lại bao nhiêu. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StockHistoryResponse {
    @JsonProperty("id")
    private UUID id;

    @JsonProperty("type")
    private EStockType type;

    @JsonProperty("sale_order_id")
    private UUID saleOrderId;

    @JsonProperty("stock_receipt_id")
    private UUID stockReceiptId;

    @JsonProperty("product_id")
    private UUID productId;

    @JsonProperty("product_code")
    private String productCode;

    @JsonProperty("product_name")
    private String productName;

    @JsonProperty("unit_name")
    private String unitName;

    @JsonProperty("account_name")
    private String accountName;

    @JsonProperty("amount")
    private BigDecimal amount;

    @JsonProperty("balance")
    private BigDecimal balance;

    @JsonProperty("note")
    private String note;

    @JsonProperty("created_at")
    private OffsetDateTime createdAt;
}

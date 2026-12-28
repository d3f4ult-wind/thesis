package com.thesis.backend.dto.stock.response;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Phiếu nhập hàng trả về cho giao diện. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StockReceiptResponse {
    @JsonProperty("id")
    private UUID id;

    @JsonProperty("code")
    private String code;

    @JsonProperty("supplier_id")
    private UUID supplierId;

    @JsonProperty("supplier_name")
    private String supplierName;

    /** null khi nhân viên xem phiếu của người khác lập (tổng tiền cũng lộ ra giá nhập). */
    @JsonProperty("total_amount")
    private Long totalAmount;

    @JsonProperty("note")
    private String note;

    @JsonProperty("account_name")
    private String accountName;

    @JsonProperty("products")
    private List<StockReceiptProductResponse> products;

    @JsonProperty("created_at")
    private OffsetDateTime createdAt;
}

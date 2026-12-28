package com.thesis.backend.dto.sale.response;

import java.math.BigDecimal;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Một món thiếu hàng, gửi kèm lỗi 409 khi lưu đơn. Ví dụ: vòi sen, muốn bán 3, kho còn 1. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SaleOrderShortageResponse {
    @JsonProperty("product_id")
    private UUID productId;

    @JsonProperty("product_name")
    private String productName;

    @JsonProperty("unit_name")
    private String unitName;

    @JsonProperty("requested")
    private BigDecimal requested;

    @JsonProperty("stock")
    private BigDecimal stock;
}

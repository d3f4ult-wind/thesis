package com.thesis.backend.dto.stock.response;

import java.math.BigDecimal;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Một dòng của phiếu nhập trả về cho giao diện. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StockReceiptProductResponse {
    @JsonProperty("id")
    private UUID id;

    @JsonProperty("product_id")
    private UUID productId;

    @JsonProperty("product_code")
    private String productCode;

    @JsonProperty("product_name")
    private String productName;

    @JsonProperty("product_unit_name")
    private String productUnitName;

    @JsonProperty("quantity")
    private BigDecimal quantity;

    /** null khi nhân viên xem phiếu của NGƯỜI KHÁC lập. Phiếu do chính mình gõ thì vẫn thấy. */
    @JsonProperty("cost_price")
    private Long costPrice;

    @JsonProperty("line_total")
    private Long lineTotal;
}

package com.thesis.backend.dto.sale.response;

import java.math.BigDecimal;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Một dòng hàng trả về cho giao diện. Mọi con số là bản chụp lúc bán. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SaleOrderProductResponse {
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

    @JsonProperty("product_sale_price")
    private Long productSalePrice;

    @JsonProperty("product_unit_price")
    private Long productUnitPrice;

    /** Giá nhập. Để null khi người xem là nhân viên. */
    @JsonProperty("product_cost_price")
    private Long productCostPrice;

    @JsonProperty("product_quantity")
    private BigDecimal productQuantity;

    @JsonProperty("line_total")
    private Long lineTotal;
}

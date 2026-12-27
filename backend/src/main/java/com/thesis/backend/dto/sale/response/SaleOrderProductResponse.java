package com.thesis.backend.dto.sale.response;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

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

    @JsonProperty("product_sale_price")
    private Long productSalePrice;

    @JsonProperty("product_cost_price")
    private Long productCostPrice;

    @JsonProperty("product_quantity")
    private Long productQuantity;

    @JsonProperty("product_discount")
    private Long productDiscount;
}

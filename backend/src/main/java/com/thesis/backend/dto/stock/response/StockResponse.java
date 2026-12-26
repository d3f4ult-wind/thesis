package com.thesis.backend.dto.stock.response;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StockResponse {
    @JsonProperty("product_id")
    private UUID productId;

    @JsonProperty("parent_id")
    private UUID parentId;

    @JsonProperty("product_code")
    private String productCode;

    @JsonProperty("product_name")
    private String productName;

    @JsonProperty("image_url")
    private String imageUrl;

    @JsonProperty("unit_id")
    private UUID unitId;

    @JsonProperty("unit_name")
    private String unitName;

    @JsonProperty("has_stock")
    private Boolean hasStock;

    @JsonProperty("validate_stock")
    private Boolean validateStock;

    @JsonProperty("min_stock")
    private Long minStock;

    @JsonProperty("max_stock")
    private Long maxStock;

    @JsonProperty("stock")
    private Long stock;
}

package com.thesis.backend.dto.stock.response;

import java.math.BigDecimal;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Một dòng ở trang Tồn kho. */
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

    @JsonProperty("unit_name")
    private String unitName;

    @JsonProperty("has_stock")
    private Boolean hasStock;

    @JsonProperty("is_active")
    private Boolean isActive;

    /** Ngưỡng sắp hết. */
    @JsonProperty("min_stock")
    private BigDecimal minStock;

    @JsonProperty("stock")
    private BigDecimal stock;
}

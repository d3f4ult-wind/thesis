package com.thesis.backend.dto.product.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

/** Trang chi tiết: sản phẩm gốc, các thuộc tính và các biến thể. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductDetailResponse {
    @JsonProperty("product")
    private ProductResponse product;

    @JsonProperty("attributes")
    private List<ProductAttributeResponse> attributes;

    @JsonProperty("variants")
    private List<ProductResponse> variants;
}

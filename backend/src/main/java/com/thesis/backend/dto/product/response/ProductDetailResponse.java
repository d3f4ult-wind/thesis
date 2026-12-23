package com.thesis.backend.dto.product.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductDetailResponse {
    @JsonProperty("product")
    private ProductResponse product;

    @JsonProperty("attributes")
    private List<ProductAttributeResponse> attributes;

    @JsonProperty("units")
    private List<ProductUnitResponse> units;

    @JsonProperty("variants")
    private List<ProductResponse> variants;
}

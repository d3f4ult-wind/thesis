package com.thesis.backend.dto.product.response;

import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

/** Thuộc tính của sản phẩm và các giá trị của nó. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductAttributeResponse {
    @JsonProperty("id")
    private UUID id;

    @JsonProperty("name")
    private String name;

    @JsonProperty("values")
    private List<ProductAttributeValueResponse> values;
}

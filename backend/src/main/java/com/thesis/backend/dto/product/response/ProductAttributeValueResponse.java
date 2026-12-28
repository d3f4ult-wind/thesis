package com.thesis.backend.dto.product.response;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

/** Một giá trị của thuộc tính. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductAttributeValueResponse {
    @JsonProperty("id")
    private UUID id;

    @JsonProperty("value")
    private String value;
}

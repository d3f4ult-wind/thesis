package com.thesis.backend.dto.product.response;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductUnitResponse {
    @JsonProperty("id")
    private UUID id;

    @JsonProperty("parent_id")
    private UUID parentId;

    @JsonProperty("name")
    private String name;

    @JsonProperty("conversion_rate")
    private Integer conversionRate;
}

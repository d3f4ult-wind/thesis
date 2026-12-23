package com.thesis.backend.dto.product.request;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ProductUnitCreateRequest {
    @JsonProperty("parent_id")
    private UUID parentId;

    @NotBlank(message = ErrorMessage.NAME_EMPTY)
    @Size(max = 255, message = ErrorMessage.NAME_INVALID_SIZE)
    @JsonProperty("name")
    private String name;

    @Positive(message = ErrorMessage.PRODUCT_UNIT_INVALID_RATE)
    @JsonProperty("conversion_rate")
    private Integer conversionRate;
}

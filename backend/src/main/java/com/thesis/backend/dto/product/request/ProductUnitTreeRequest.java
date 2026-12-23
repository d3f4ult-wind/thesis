package com.thesis.backend.dto.product.request;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ProductUnitTreeRequest {
    @NotBlank(message = ErrorMessage.NAME_EMPTY)
    @Size(max = 255, message = ErrorMessage.NAME_INVALID_SIZE)
    @JsonProperty("name")
    private String name;

    @JsonProperty("sub_units")
    private List<@NotNull(message = ErrorMessage.PRODUCT_UNIT_INVALID) @Valid ProductSubUnitRequest> subUnits;
}

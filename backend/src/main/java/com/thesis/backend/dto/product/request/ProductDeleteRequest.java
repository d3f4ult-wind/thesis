package com.thesis.backend.dto.product.request;

import java.util.Set;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ProductDeleteRequest {
    @NotEmpty(message = ErrorMessage.PRODUCT_DELETE_EMPTY)
    @JsonProperty("ids")
    private Set<@NotNull(message = ErrorMessage.PRODUCT_NOT_FOUND) UUID> ids;
}

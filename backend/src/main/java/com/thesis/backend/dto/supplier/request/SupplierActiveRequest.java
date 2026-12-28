package com.thesis.backend.dto.supplier.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** false = ngừng hợp tác, true = hợp tác lại. */
@Data
public class SupplierActiveRequest {
    @NotNull(message = ErrorMessage.EMPTY_ACTIVE)
    @JsonProperty("is_active")
    private Boolean isActive;
}

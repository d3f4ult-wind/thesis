package com.thesis.backend.dto.money.request;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class MoneyAdjustRequest {
    @NotNull(message = ErrorMessage.CUSTOMER_NOT_FOUND)
    @JsonProperty("customer_id")
    private UUID customerId;

    @NotNull(message = ErrorMessage.MONEY_INVALID_DEBT)
    @Min(value = -999_999_999_999_999L, message = ErrorMessage.MONEY_INVALID_DEBT)
    @Max(value = 999_999_999_999_999L, message = ErrorMessage.MONEY_INVALID_DEBT)
    @JsonProperty("debt")
    private Long debt;
}

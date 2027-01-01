package com.thesis.backend.dto.money.request;

import java.time.OffsetDateTime;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class MoneyUpdateRequest {
    @NotNull(message = ErrorMessage.MONEY_INVALID_AMOUNT)
    @Min(value = -999_999_999_999_999L, message = ErrorMessage.MONEY_INVALID_AMOUNT)
    @Max(value = 999_999_999_999_999L, message = ErrorMessage.MONEY_INVALID_AMOUNT)
    @JsonProperty("amount")
    private Long amount;

    @JsonProperty("created_at")
    private OffsetDateTime createdAt;
}

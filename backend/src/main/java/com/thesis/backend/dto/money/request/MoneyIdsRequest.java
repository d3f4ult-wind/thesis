package com.thesis.backend.dto.money.request;

import java.util.Set;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class MoneyIdsRequest {
    @NotEmpty(message = ErrorMessage.MONEY_EMPTY_IDS)
    @JsonProperty("ids")
    private Set<@NotNull(message = ErrorMessage.MONEY_NOT_FOUND) UUID> ids;
}

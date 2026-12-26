package com.thesis.backend.dto.stock.request;

import java.util.Set;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StockDeleteRequest {
    @NotEmpty(message = ErrorMessage.STOCK_DELETE_EMPTY)
    @JsonProperty("ids")
    private Set<@NotNull(message = ErrorMessage.STOCK_NOT_FOUND) UUID> ids;
}

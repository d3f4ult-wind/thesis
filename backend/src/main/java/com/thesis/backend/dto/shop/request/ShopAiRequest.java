package com.thesis.backend.dto.shop.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.enums.EAiModel;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.ToString;

@Data
public class ShopAiRequest {
    @NotNull(message = ErrorMessage.AI_INVALID_MODEL)
    @JsonProperty("model")
    private EAiModel model;

    @ToString.Exclude
    @JsonProperty("api_key")
    private String apiKey;
}

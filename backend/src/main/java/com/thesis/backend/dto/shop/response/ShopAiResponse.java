package com.thesis.backend.dto.shop.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.enums.EAiModel;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ShopAiResponse {
    @JsonProperty("model")
    private EAiModel model;

    @JsonProperty("models")
    private List<ShopAiModelResponse> models;
}

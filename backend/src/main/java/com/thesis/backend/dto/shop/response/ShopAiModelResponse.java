package com.thesis.backend.dto.shop.response;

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
public class ShopAiModelResponse {
    @JsonProperty("value")
    private EAiModel value;

    @JsonProperty("name")
    private String name;
}

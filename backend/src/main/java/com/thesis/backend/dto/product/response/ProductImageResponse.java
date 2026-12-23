package com.thesis.backend.dto.product.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductImageResponse {
    @JsonProperty("image_url")
    private String imageUrl;
}

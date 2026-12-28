package com.thesis.backend.dto.product.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

/** Đường dẫn của ảnh vừa tải lên, giao diện gửi lại đường dẫn này khi lưu sản phẩm. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductImageResponse {
    @JsonProperty("image_url")
    private String imageUrl;
}

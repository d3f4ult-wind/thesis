package com.thesis.backend.dto.shop.response;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

/** Thông tin cửa hàng. roleCode là vai trò của người đang gọi ở cửa hàng này, giao diện dùng để ẩn hiện menu. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ShopResponse {
    @JsonProperty("id")
    private UUID id;

    @JsonProperty("name")
    private String name;

    @JsonProperty("description")
    private String description;

    @JsonProperty("address")
    private String address;

    @JsonProperty("phone")
    private String phone;

    @JsonProperty("tax_code")
    private String taxCode;

    /** Vai trò của NGƯỜI ĐANG XEM trong cửa hàng này, giao diện dựa vào đây để ẩn hiện menu. */
    @JsonProperty("role_code")
    private String roleCode;

    @JsonProperty("created_at")
    private OffsetDateTime createdAt;

    @JsonProperty("updated_at")
    private OffsetDateTime updatedAt;
}

package com.thesis.backend.dto.account.response;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

/** Thông tin tài khoản trả về giao diện. Không bao giờ có mật khẩu hay PIN, chỉ cho biết đã đặt PIN chưa. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AccountResponse {
    @JsonProperty("id")
    private UUID id;

    @JsonProperty("name")
    private String name;

    @JsonProperty("phone")
    private String phone;

    @JsonProperty("is_admin")
    private Boolean isAdmin;

    @JsonProperty("is_active")
    private Boolean isActive;

    /** Đã đặt mã PIN chưa. Không bao giờ gửi mật khẩu hay PIN về giao diện, kể cả bản băm. */
    @JsonProperty("has_pin")
    private Boolean hasPin;

    @JsonProperty("created_at")
    private OffsetDateTime createdAt;

    @JsonProperty("updated_at")
    private OffsetDateTime updatedAt;
}

package com.thesis.backend.dto.auth.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

/** Vé vào cửa 15 phút. Thẻ dài ngày không nằm ở đây mà nằm trong cookie HttpOnly. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuthLoginResponse {
    @JsonProperty("access_token")
    private String accessToken;
}

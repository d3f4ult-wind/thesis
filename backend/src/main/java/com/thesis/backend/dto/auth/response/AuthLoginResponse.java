package com.thesis.backend.dto.auth.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuthLoginResponse {
    @JsonProperty("access_token")
    private String accessToken;
}

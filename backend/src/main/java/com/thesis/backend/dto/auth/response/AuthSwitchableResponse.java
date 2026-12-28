package com.thesis.backend.dto.auth.response;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Một người có thể đổi sang bằng mã PIN. Chỉ gửi tên, không gửi số điện thoại, vì khách đứng cạnh cũng nhìn thấy. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuthSwitchableResponse {
    @JsonProperty("id")
    private UUID id;

    @JsonProperty("name")
    private String name;
}

package com.thesis.backend.dto.history.response;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.enums.ETypeReference;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ActionHistoryResponse {
    @JsonProperty("id")
    private UUID id;

    @JsonProperty("account_name")
    private String accountName;

    @JsonProperty("account_phone")
    private String accountPhone;

    @JsonProperty("type")
    private ETypeReference type;

    @JsonProperty("action")
    private String action;

    @JsonProperty("detail")
    private String detail;

    @JsonProperty("created_at")
    private OffsetDateTime createdAt;
}

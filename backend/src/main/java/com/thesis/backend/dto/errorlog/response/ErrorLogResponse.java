package com.thesis.backend.dto.errorlog.response;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Một lỗi hệ thống trả về cho quản trị viên. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ErrorLogResponse {
    @JsonProperty("id")
    private UUID id;

    @JsonProperty("code")
    private String code;

    @JsonProperty("account_name")
    private String accountName;

    @JsonProperty("method")
    private String method;

    @JsonProperty("path")
    private String path;

    @JsonProperty("error_type")
    private String errorType;

    @JsonProperty("message")
    private String message;

    @JsonProperty("stack_trace")
    private String stackTrace;

    @JsonProperty("resolved_at")
    private OffsetDateTime resolvedAt;

    @JsonProperty("created_at")
    private OffsetDateTime createdAt;
}

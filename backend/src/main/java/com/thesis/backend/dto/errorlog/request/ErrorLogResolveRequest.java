package com.thesis.backend.dto.errorlog.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** true = đã sửa xong lỗi này, false = mở lại. */
@Data
public class ErrorLogResolveRequest {
    @NotNull(message = ErrorMessage.EMPTY_ACTIVE)
    @JsonProperty("is_resolved")
    private Boolean isResolved;
}

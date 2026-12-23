package com.thesis.backend.dto.history.request;

import java.util.Set;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ActionHistoryDeleteRequest {
    @NotEmpty(message = ErrorMessage.HISTORY_DELETE_EMPTY)
    @JsonProperty("ids")
    private Set<@NotNull(message = ErrorMessage.HISTORY_NOT_FOUND) UUID> ids;
}

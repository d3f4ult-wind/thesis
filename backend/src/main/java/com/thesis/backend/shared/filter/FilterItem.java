package com.thesis.backend.shared.filter;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class FilterItem {
    @NotBlank(message = ErrorMessage.FILTER_EMPTY_NAME)
    @JsonProperty("name")
    private String name;

    @NotNull(message = ErrorMessage.FILTER_EMPTY_TYPE)
    @JsonProperty("type")
    private FilterType type;

    @JsonProperty("value")
    private String value;

    @JsonProperty("values")
    private List<String> values;
}

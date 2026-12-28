package com.thesis.backend.shared.filter;

import org.springframework.data.domain.Sort;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** Xếp theo cột nào, tăng (ASC) hay giảm (DESC). */
@Data
public class SortItem {
    @NotBlank(message = ErrorMessage.FILTER_INVALID_SORT)
    @JsonProperty("name")
    private String name;

    @JsonProperty("direction")
    private Sort.Direction direction = Sort.Direction.ASC;
}

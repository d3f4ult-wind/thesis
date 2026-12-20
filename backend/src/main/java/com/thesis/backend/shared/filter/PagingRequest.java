package com.thesis.backend.shared.filter;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PagingRequest {
    @Valid
    @JsonProperty("filters")
    private List<FilterItem> filters = new ArrayList<>();

    @Valid
    @JsonProperty("sort")
    private SortItem sort;

    @Min(value = 1, message = ErrorMessage.PAGING_INVALID_PAGE_INDEX)
    @JsonProperty("page_index")
    private int pageIndex = 1;

    @Min(value = 1, message = ErrorMessage.PAGING_INVALID_PAGE_SIZE)
    @Max(value = 100, message = ErrorMessage.PAGING_INVALID_PAGE_SIZE)
    @JsonProperty("page_size")
    private int pageSize = 20;
}

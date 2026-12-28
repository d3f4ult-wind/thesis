package com.thesis.backend.shared.filter;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Phần chung của mọi yêu cầu xem danh sách: trang mấy, mỗi trang bao nhiêu dòng, lọc và xếp theo gì. */
@Getter
@Setter
public class PagingRequest {
    @Valid
    @Size(max = 20, message = ErrorMessage.FILTER_TOO_MANY)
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

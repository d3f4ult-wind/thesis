package com.thesis.backend.shared.filter;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Yêu cầu xem danh sách có thêm ô tìm kiếm và khoảng ngày. */
@Getter
@Setter
public class TableFilterRequest extends PagingRequest {
    @Size(max = 200, message = ErrorMessage.FILTER_KEYWORD_TOO_LONG)
    @JsonProperty("keyword")
    private String keyword;

    @JsonProperty("from_date")
    private LocalDate fromDate;

    @JsonProperty("to_date")
    private LocalDate toDate;
}

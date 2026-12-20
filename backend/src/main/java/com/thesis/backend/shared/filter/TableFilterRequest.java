package com.thesis.backend.shared.filter;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TableFilterRequest extends PagingRequest {
    @JsonProperty("keyword")
    private String keyword;

    @JsonProperty("from_date")
    private LocalDate fromDate;

    @JsonProperty("to_date")
    private LocalDate toDate;
}

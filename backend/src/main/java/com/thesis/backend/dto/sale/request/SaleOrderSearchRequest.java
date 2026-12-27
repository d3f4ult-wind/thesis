package com.thesis.backend.dto.sale.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.filter.TableFilterRequest;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SaleOrderSearchRequest extends TableFilterRequest {
    @JsonProperty("product_keyword")
    private String productKeyword;
}

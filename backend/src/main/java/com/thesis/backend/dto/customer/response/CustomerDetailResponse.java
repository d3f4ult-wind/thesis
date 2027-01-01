package com.thesis.backend.dto.customer.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CustomerDetailResponse {
    @JsonProperty("customer")
    private CustomerResponse customer;

    @JsonProperty("revenue")
    private Long revenue;

    @JsonProperty("debt")
    private Long debt;

    @JsonProperty("order_count")
    private Long orderCount;
}

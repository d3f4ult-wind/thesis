package com.thesis.backend.mapper.customer;

import java.util.List;

import org.mapstruct.Mapper;

import com.thesis.backend.dto.customer.response.CustomerResponse;
import com.thesis.backend.entity.customer.Customer;

@Mapper(componentModel = "spring")
public interface CustomerMapper {
    CustomerResponse toResponse(Customer customer);

    List<CustomerResponse> toResponses(List<Customer> customers);
}

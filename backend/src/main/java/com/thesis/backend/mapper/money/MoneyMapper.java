package com.thesis.backend.mapper.money;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.thesis.backend.dto.money.response.MoneyResponse;
import com.thesis.backend.entity.money.Money;

@Mapper(componentModel = "spring")
public interface MoneyMapper {
    @Mapping(target = "customerId", source = "customer.id")
    @Mapping(target = "saleOrderId", source = "saleOrder.id")
    @Mapping(target = "saleOrderCode", source = "saleOrder.code")
    @Mapping(target = "accountName", source = "account.name")
    @Mapping(target = "accountPhone", source = "account.phone")
    MoneyResponse toResponse(Money money);

    List<MoneyResponse> toResponses(List<Money> moneys);
}

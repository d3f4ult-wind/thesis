package com.thesis.backend.mapper.sale;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.thesis.backend.dto.sale.response.SaleOrderProductResponse;
import com.thesis.backend.dto.sale.response.SaleOrderResponse;
import com.thesis.backend.entity.sale.SaleOrder;
import com.thesis.backend.entity.sale.SaleOrderProduct;

@Mapper(componentModel = "spring")
public interface SaleOrderMapper {
    @Mapping(target = "accountPhone", source = "saleOrder.account.phone")
    @Mapping(target = "products", source = "products")
    SaleOrderResponse toResponse(SaleOrder saleOrder, List<SaleOrderProduct> products);

    @Mapping(target = "productId", source = "product.id")
    SaleOrderProductResponse toProductResponse(SaleOrderProduct product);
}

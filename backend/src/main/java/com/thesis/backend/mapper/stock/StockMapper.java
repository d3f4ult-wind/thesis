package com.thesis.backend.mapper.stock;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.thesis.backend.dto.stock.response.StockHistoryResponse;
import com.thesis.backend.dto.stock.response.StockResponse;
import com.thesis.backend.entity.product.Product;
import com.thesis.backend.entity.stock.Stock;

@Mapper(componentModel = "spring")
public interface StockMapper {
    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "parentId", source = "product.parent.id")
    @Mapping(target = "productCode", source = "product.code")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "unitId", source = "product.unit.id")
    @Mapping(target = "unitName", source = "product.unit.name")
    @Mapping(target = "stock", source = "stock")
    StockResponse toResponse(Product product, Long stock);

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productCode", source = "product.code")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "saleOrderId", source = "saleOrder.id")
    @Mapping(target = "accountName", source = "account.name")
    @Mapping(target = "accountPhone", source = "account.phone")
    StockHistoryResponse toHistoryResponse(Stock stock);

    List<StockHistoryResponse> toHistoryResponses(List<Stock> stocks);
}

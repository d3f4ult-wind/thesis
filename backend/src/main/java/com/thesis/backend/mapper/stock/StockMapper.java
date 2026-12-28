package com.thesis.backend.mapper.stock;

import java.math.BigDecimal;
import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.thesis.backend.dto.stock.response.StockHistoryResponse;
import com.thesis.backend.dto.stock.response.StockReceiptProductResponse;
import com.thesis.backend.dto.stock.response.StockReceiptResponse;
import com.thesis.backend.dto.stock.response.StockResponse;
import com.thesis.backend.entity.product.Product;
import com.thesis.backend.entity.stock.Stock;
import com.thesis.backend.entity.stock.StockReceipt;
import com.thesis.backend.entity.stock.StockReceiptProduct;

/** Đổi dữ liệu kho trong database thành dạng trả về cho giao diện. MapStruct tự viết phần thân các hàm. */
@Mapper(componentModel = "spring")
public interface StockMapper {
    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "parentId", source = "product.parent.id")
    @Mapping(target = "productCode", source = "product.code")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "stock", source = "stock")
    StockResponse toResponse(Product product, BigDecimal stock);

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productCode", source = "product.code")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "unitName", source = "product.unitName")
    @Mapping(target = "saleOrderId", source = "saleOrder.id")
    @Mapping(target = "stockReceiptId", source = "stockReceipt.id")
    @Mapping(target = "accountName", source = "account.name")
    StockHistoryResponse toHistoryResponse(Stock stock);

    List<StockHistoryResponse> toHistoryResponses(List<Stock> stocks);

    @Mapping(target = "supplierId", source = "receipt.supplier.id")
    @Mapping(target = "supplierName", source = "receipt.supplier.name")
    @Mapping(target = "accountName", source = "receipt.account.name")
    @Mapping(target = "products", source = "products")
    StockReceiptResponse toReceiptResponse(StockReceipt receipt, List<StockReceiptProduct> products);

    @Mapping(target = "productId", source = "product.id")
    StockReceiptProductResponse toReceiptProductResponse(StockReceiptProduct product);
}

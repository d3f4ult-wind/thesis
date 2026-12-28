package com.thesis.backend.mapper.sale;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.thesis.backend.dto.sale.response.SaleOrderProductResponse;
import com.thesis.backend.dto.sale.response.SaleOrderResponse;
import com.thesis.backend.entity.sale.SaleOrder;
import com.thesis.backend.entity.sale.SaleOrderProduct;

/**
 * Đổi đơn hàng trong database thành dạng trả về cho giao diện.
 * MapStruct đọc file này lúc biên dịch rồi tự viết code chép từng trường. Trường nào khác tên thì chỉ rõ bằng @Mapping.
 */
@Mapper(componentModel = "spring")
public interface SaleOrderMapper {
    @Mapping(target = "accountName", source = "saleOrder.account.name")
    @Mapping(target = "accountPhone", source = "saleOrder.account.phone")
    @Mapping(target = "products", source = "products")
    SaleOrderResponse toResponse(SaleOrder saleOrder, List<SaleOrderProduct> products);

    @Mapping(target = "productId", source = "product.id")
    SaleOrderProductResponse toProductResponse(SaleOrderProduct product);
}

package com.thesis.backend.mapper.product;

import java.util.List;
import java.util.UUID;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.thesis.backend.dto.product.request.ProductUpdateRequest;
import com.thesis.backend.dto.product.response.ProductAttributeResponse;
import com.thesis.backend.dto.product.response.ProductAttributeValueResponse;
import com.thesis.backend.dto.product.response.ProductCategoryResponse;
import com.thesis.backend.dto.product.response.ProductResponse;
import com.thesis.backend.dto.product.response.ProductUnitResponse;
import com.thesis.backend.entity.product.Product;
import com.thesis.backend.entity.product.ProductAttribute;
import com.thesis.backend.entity.product.ProductAttributeValue;
import com.thesis.backend.entity.product.ProductCategory;
import com.thesis.backend.entity.product.ProductUnit;

@Mapper(componentModel = "spring")
public interface ProductMapper {
    @Mapping(target = "shopId", source = "product.shop.id")
    @Mapping(target = "parentId", source = "product.parent.id")
    @Mapping(target = "productCategoryId", source = "product.productCategory.id")
    @Mapping(target = "unitId", source = "product.unit.id")
    @Mapping(target = "attributeValueIds", source = "attributeValueIds")
    @Mapping(target = "stock", source = "stock")
    ProductResponse toResponse(Product product, List<UUID> attributeValueIds, Long stock);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "name", expression = "java(request.getName().trim())")
    @Mapping(target = "description", source = "description")
    @Mapping(target = "salePrice", source = "salePrice")
    @Mapping(target = "costPrice", source = "costPrice")
    void update(ProductUpdateRequest request, @MappingTarget Product product);

    @Mapping(target = "shopId", source = "shop.id")
    ProductCategoryResponse toCategoryResponse(ProductCategory category);

    List<ProductCategoryResponse> toCategoryResponses(List<ProductCategory> categories);

    @Mapping(target = "values", source = "values")
    ProductAttributeResponse toAttributeResponse(ProductAttribute attribute, List<ProductAttributeValue> values);

    ProductAttributeValueResponse toAttributeValueResponse(ProductAttributeValue value);

    @Mapping(target = "parentId", source = "parent.id")
    ProductUnitResponse toUnitResponse(ProductUnit unit);

    List<ProductUnitResponse> toUnitResponses(List<ProductUnit> units);
}

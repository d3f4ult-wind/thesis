package com.thesis.backend.mapper.shop;

import java.util.List;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.thesis.backend.dto.shop.request.ShopUpdateRequest;
import com.thesis.backend.dto.shop.response.ShopResponse;
import com.thesis.backend.entity.shop.Shop;

@Mapper(componentModel = "spring")
public interface ShopMapper {
    @Mapping(target = "ownerId", source = "owner.id")
    @Mapping(target = "ownerPhone", source = "owner.phone")
    ShopResponse toResponse(Shop shop);

    List<ShopResponse> toResponses(List<Shop> shops);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "name", expression = "java(request.getName().trim())")
    void update(ShopUpdateRequest request, @MappingTarget Shop shop);
}

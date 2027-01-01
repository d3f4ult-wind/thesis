package com.thesis.backend.mapper.shop;

import java.util.List;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.thesis.backend.dto.shop.request.ShopUpdateRequest;
import com.thesis.backend.dto.shop.response.ShopAccountResponse;
import com.thesis.backend.dto.shop.response.ShopResponse;
import com.thesis.backend.dto.shop.response.ShopSwitchAccountResponse;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.entity.shop.ShopAccount;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;

@Mapper(componentModel = "spring", imports = ShopServiceExtension.class)
public interface ShopMapper {
    @Mapping(target = "roleCode", ignore = true)
    ShopResponse toResponse(Shop shop);

    List<ShopResponse> toResponses(List<Shop> shops);

    @Mapping(target = "id", source = "account.id")
    @Mapping(target = "name", source = "account.name")
    @Mapping(target = "phone", source = "account.phone")
    @Mapping(target = "isActive", source = "account.isActive")
    ShopAccountResponse toAccountResponse(ShopAccount shopAccount);

    @Mapping(target = "id", source = "account.id")
    @Mapping(target = "name", source = "account.name")
    @Mapping(target = "phone", source = "account.phone")
    ShopSwitchAccountResponse toSwitchAccountResponse(ShopAccount shopAccount);

    List<ShopAccountResponse> toAccountResponses(List<ShopAccount> shopAccounts);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "name", expression = "java(request.getName().trim())")
    @Mapping(target = "address", expression = "java(ShopServiceExtension.toAddress(request.getAddress()))")
    void update(ShopUpdateRequest request, @MappingTarget Shop shop);
}

package com.thesis.backend.service.shop;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.shop.request.ShopCreateRequest;
import com.thesis.backend.dto.shop.request.ShopUpdateRequest;
import com.thesis.backend.dto.shop.response.ShopResponse;
import com.thesis.backend.entity.account.Account;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.mapper.shop.ShopMapper;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.service.account.RoleService;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.ERole;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ShopService {
    private final ShopRepository _shopRepository;
    private final AccountRepository _accountRepository;
    private final ShopMapper _shopMapper;

    @Transactional
    public ShopResponse create(UserHeader user, ShopCreateRequest request) {
        RoleService.checkAdminRole(user);

        Account owner = _accountRepository.findById(request.getOwnerId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.ACCOUNT_NOT_FOUND));

        Shop shop = _shopRepository.save(Shop.builder()
                .name(request.getName().trim())
                .owner(owner)
                .build());

        return _shopMapper.toResponse(shop);
    }

    @Transactional
    public ShopResponse update(UserHeader user, UUID shopId, ShopUpdateRequest request) {
        if (!RoleService.hasRole(user.getRoleCode(), ERole.MANAGE)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorMessage.SHOP_FORBIDDEN);
        }

        Shop shop = _shopRepository.findById(shopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.SHOP_NOT_FOUND));

        if (!shop.getOwner().getId().toString().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorMessage.SHOP_FORBIDDEN);
        }

        _shopMapper.update(request, shop);

        return _shopMapper.toResponse(_shopRepository.saveAndFlush(shop));
    }
}

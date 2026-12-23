package com.thesis.backend.service.shop;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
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
import com.thesis.backend.service.history.ActionHistoryService.ActionHistoryServiceExtension;
import com.thesis.backend.service.history.ActionHistoryService;
import com.thesis.backend.shared.constant.ActionMessage;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.ERole;
import com.thesis.backend.shared.enums.ETypeReference;
import com.thesis.backend.shared.filter.FilterConfig;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.SpecificationBuilder;
import com.thesis.backend.shared.filter.TableFilterRequest;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ShopService {
    private final ShopRepository _shopRepository;
    private final AccountRepository _accountRepository;
    private final ShopMapper _shopMapper;
    private final ActionHistoryService _actionHistoryService;

    @Transactional(readOnly = true)
    public PagedResponse<ShopResponse> searchAll(UserHeader user, TableFilterRequest request) {
        RoleService.checkAdminRole(user);

        return ShopServiceExtension.search(_shopRepository, _shopMapper,
                SpecificationBuilder.build(request, ShopFilterConfig.ADMIN_CONFIG), request,
                ShopFilterConfig.ADMIN_CONFIG);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ShopResponse> searchOwned(UserHeader user, TableFilterRequest request) {
        if (!RoleService.hasRole(user.getRoleCode(), ERole.MANAGE)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorMessage.ACCOUNT_FORBIDDEN);
        }

        UUID ownerId = UUID.fromString(user.getId());
        Specification<Shop> filter = SpecificationBuilder.build(request, ShopFilterConfig.MANAGE_CONFIG);
        return ShopServiceExtension.search(_shopRepository, _shopMapper,
                filter.and((root, query, cb) -> cb.equal(root.get("owner").get("id"), ownerId)), request,
                ShopFilterConfig.MANAGE_CONFIG);
    }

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
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);
        String oldInfo = ShopServiceExtension.toHistoryInfo(shop);

        _shopMapper.update(request, shop);
        shop = _shopRepository.saveAndFlush(shop);

        String newInfo = ShopServiceExtension.toHistoryInfo(shop);
        if (!oldInfo.equals(newInfo)) {
            _actionHistoryService.create(user, shop, ETypeReference.SHOP, ActionMessage.UPDATE,
                    ActionHistoryServiceExtension.toUpdateDetail(oldInfo, newInfo));
        }

        return _shopMapper.toResponse(shop);
    }

    public static class ShopServiceExtension {
        private ShopServiceExtension() {
        }

        public static Shop getManagedShop(ShopRepository shopRepository, UserHeader user, UUID shopId) {
            if (!RoleService.hasRole(user.getRoleCode(), ERole.MANAGE)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorMessage.SHOP_FORBIDDEN);
            }

            Shop shop = shopRepository.findById(shopId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.SHOP_NOT_FOUND));

            if (!shop.getOwner().getId().toString().equals(user.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorMessage.SHOP_FORBIDDEN);
            }

            return shop;
        }

        public static PagedResponse<ShopResponse> search(ShopRepository shopRepository, ShopMapper shopMapper,
                Specification<Shop> specification, TableFilterRequest request, FilterConfig config) {
            Pageable pageable = SpecificationBuilder.toPageable(request, config);
            Page<Shop> page = shopRepository.findAll(specification, pageable);
            return PagedResponse.of(page, shopMapper::toResponses);
        }

        public static String toHistoryInfo(Shop shop) {
            return String.join("\n",
                    "Tên shop: " + shop.getName());
        }
    }
}

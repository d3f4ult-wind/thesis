package com.thesis.backend.service.shop;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.shop.request.ShopCreateRequest;
import com.thesis.backend.dto.shop.request.ShopUpdateAdminRequest;
import com.thesis.backend.dto.shop.request.ShopUpdateRequest;
import com.thesis.backend.dto.shop.response.ShopResponse;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.entity.shop.ShopAccount;
import com.thesis.backend.mapper.shop.ShopMapper;
import com.thesis.backend.repository.shop.ShopAccountRepository;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.service.account.AdminService.AdminServiceExtension;
import com.thesis.backend.service.account.RoleService;
import com.thesis.backend.service.history.ActionHistoryService.ActionHistoryServiceExtension;
import com.thesis.backend.service.cache.CacheService;
import com.thesis.backend.service.history.ActionHistoryService;
import com.thesis.backend.shared.constant.ActionMessage;
import com.thesis.backend.shared.constant.CacheKey;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.ERole;
import com.thesis.backend.shared.enums.ETypeReference;
import com.thesis.backend.shared.filter.FilterConfig;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.SpecificationBuilder;
import com.thesis.backend.shared.filter.TableFilterRequest;

import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ShopService {
    private final ShopRepository _shopRepository;
    private final ShopAccountRepository _shopAccountRepository;
    private final ShopAccountService _shopAccountService;
    private final ShopMapper _shopMapper;
    private final ActionHistoryService _actionHistoryService;
    private final CacheService _cacheService;

    @Transactional(readOnly = true)
    public PagedResponse<ShopResponse> searchAll(UserHeader user, TableFilterRequest request) {
        AdminServiceExtension.checkAdmin(user);

        return ShopServiceExtension.search(_shopRepository, _shopMapper,
                SpecificationBuilder.build(request, ShopFilterConfig.CONFIG), request,
                ShopFilterConfig.CONFIG);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ShopResponse> search(UserHeader user, TableFilterRequest request) {
        UUID accountId = UUID.fromString(user.getId());
        Specification<Shop> filter = SpecificationBuilder.build(request, ShopFilterConfig.CONFIG);
        PagedResponse<ShopResponse> response = ShopServiceExtension.search(_shopRepository, _shopMapper,
                filter.and(ShopServiceExtension.hasAccount(accountId)), request, ShopFilterConfig.CONFIG);

        List<UUID> shopIds = response.getItems().stream().map(ShopResponse::getId).toList();
        Map<UUID, String> roleCodes = _shopAccountRepository.findByIdAccountIdAndIdShopIdIn(accountId, shopIds)
                .stream()
                .collect(Collectors.toMap(shopAccount -> shopAccount.getId().getShopId(), ShopAccount::getRoleCode));
        response.getItems().forEach(shop -> shop.setRoleCode(roleCodes.get(shop.getId())));

        return response;
    }

    @Transactional
    public ShopResponse create(UserHeader user, ShopCreateRequest request) {
        AdminServiceExtension.checkAdmin(user);

        Shop shop = _shopRepository.save(Shop.builder()
                .name(request.getName().trim())
                .address(ShopServiceExtension.toAddress(request.getAddress()))
                .build());
        if (request.getAccounts() != null) {
            _shopAccountService.updateAll(user, shop, request.getAccounts());
        }

        return _shopMapper.toResponse(shop);
    }

    @Transactional
    public ShopResponse updateAdmin(UserHeader user, UUID shopId, ShopUpdateAdminRequest request) {
        AdminServiceExtension.checkAdmin(user);

        Shop shop = ShopServiceExtension.updateInfo(_shopRepository, _shopMapper, _actionHistoryService, user,
                ShopServiceExtension.getShop(_shopRepository, shopId), request);
        _shopAccountService.updateAll(user, shop, request.getAccounts());

        return _shopMapper.toResponse(shop);
    }

    @Transactional
    public ShopResponse update(UserHeader user, UUID shopId, ShopUpdateRequest request) {
        Shop shop = ShopServiceExtension.updateInfo(_shopRepository, _shopMapper, _actionHistoryService, user,
                ShopServiceExtension.getManagedShop(_shopRepository, user, shopId), request);

        ShopResponse response = _shopMapper.toResponse(shop);
        response.setRoleCode(_shopRepository.findRoleCode(shopId, UUID.fromString(user.getId())).orElse(null));
        return response;
    }

    @Transactional
    public boolean delete(UserHeader user, UUID shopId) {
        AdminServiceExtension.checkAdmin(user);

        ShopServiceExtension.getShop(_shopRepository, shopId);
        _shopRepository.deleteDirectly(shopId);
        _cacheService.delete(CacheKey.GEMINI_API_KEY + ":" + shopId);
        _cacheService.delete(CacheKey.GEMINI_MODEL + ":" + shopId);

        return true;
    }

    public static class ShopServiceExtension {
        private ShopServiceExtension() {
        }

        public static Shop getShop(ShopRepository shopRepository, UUID shopId) {
            return shopRepository.findById(shopId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.SHOP_NOT_FOUND));
        }

        public static Specification<Shop> hasAccount(UUID accountId) {
            return (root, query, cb) -> {
                Subquery<UUID> shopIds = query.subquery(UUID.class);
                Root<ShopAccount> shopAccount = shopIds.from(ShopAccount.class);
                shopIds.select(shopAccount.get("id").get("shopId"))
                        .where(cb.equal(shopAccount.get("id").get("accountId"), accountId));
                return root.get("id").in(shopIds);
            };
        }

        public static Shop getManagedShop(ShopRepository shopRepository, UserHeader user, UUID shopId) {
            return getShopByRoles(shopRepository, user, shopId, ERole.MANAGE);
        }

        public static Shop getShopByRoles(ShopRepository shopRepository, UserHeader user, UUID shopId,
                ERole... roles) {
            Shop shop = getShop(shopRepository, shopId);

            String roleCode = shopRepository.findRoleCode(shopId, UUID.fromString(user.getId())).orElse(null);
            if (Arrays.stream(roles).noneMatch(role -> RoleService.hasRole(roleCode, role))) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorMessage.SHOP_FORBIDDEN);
            }

            return shop;
        }

        public static Shop updateInfo(ShopRepository shopRepository, ShopMapper shopMapper,
                ActionHistoryService actionHistoryService, UserHeader user, Shop shop, ShopUpdateRequest request) {
            String oldInfo = toHistoryInfo(shop);

            shopMapper.update(request, shop);
            Shop updatedShop = shopRepository.saveAndFlush(shop);

            String newInfo = toHistoryInfo(updatedShop);
            if (!oldInfo.equals(newInfo)) {
                actionHistoryService.create(user, updatedShop, ETypeReference.SHOP, ActionMessage.UPDATE,
                        ActionHistoryServiceExtension.toUpdateDetail(oldInfo, newInfo));
            }

            return updatedShop;
        }

        public static PagedResponse<ShopResponse> search(ShopRepository shopRepository, ShopMapper shopMapper,
                Specification<Shop> specification, TableFilterRequest request, FilterConfig config) {
            Pageable pageable = SpecificationBuilder.toPageable(request, config);
            Page<Shop> page = shopRepository.findAll(specification, pageable);
            return PagedResponse.of(page, shopMapper::toResponses);
        }

        public static String toHistoryInfo(Shop shop) {
            return String.join("\n",
                    "Tên shop: " + shop.getName(),
                    "Địa chỉ: " + (shop.getAddress() == null ? "Không có" : shop.getAddress()));
        }

        public static String toAddress(String address) {
            return address == null || address.isBlank() ? null : address.trim();
        }
    }
}

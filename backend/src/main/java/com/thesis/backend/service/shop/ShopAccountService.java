package com.thesis.backend.service.shop;

import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.shop.request.ShopAccountRoleRequest;
import com.thesis.backend.dto.shop.response.ShopAccountResponse;
import com.thesis.backend.dto.shop.response.ShopSwitchAccountResponse;
import com.thesis.backend.entity.account.Account;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.entity.shop.ShopAccount;
import com.thesis.backend.entity.shop.ShopAccountId;
import com.thesis.backend.mapper.shop.ShopMapper;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.repository.shop.ShopAccountRepository;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.service.account.AdminService.AdminServiceExtension;
import com.thesis.backend.service.account.RoleService;
import com.thesis.backend.service.history.ActionHistoryService;
import com.thesis.backend.service.history.ActionHistoryService.ActionHistoryServiceExtension;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;
import com.thesis.backend.shared.constant.ActionMessage;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.ERole;
import com.thesis.backend.shared.enums.ETypeReference;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ShopAccountService {
    private final ShopAccountRepository _shopAccountRepository;
    private final ShopRepository _shopRepository;
    private final AccountRepository _accountRepository;
    private final ShopMapper _shopMapper;
    private final ActionHistoryService _actionHistoryService;

    @Transactional(readOnly = true)
    public List<ShopAccountResponse> getAll(UserHeader user, UUID shopId) {
        AdminServiceExtension.checkAdmin(user);
        ShopServiceExtension.getShop(_shopRepository, shopId);

        return _shopMapper.toAccountResponses(_shopAccountRepository.findByIdShopIdOrderByCreatedAt(shopId));
    }

    @Transactional(readOnly = true)
    public List<ShopSwitchAccountResponse> getSwitchAccounts(UserHeader user, UUID shopId) {
        ShopServiceExtension.getShopByRoles(_shopRepository, user, shopId, ERole.values());
        String userRoleCode = _shopRepository.findRoleCode(shopId, UUID.fromString(user.getId())).orElse(null);

        return _shopAccountRepository.findByIdShopIdOrderByCreatedAt(shopId).stream()
                .filter(shopAccount -> Boolean.TRUE.equals(shopAccount.getAccount().getIsActive())
                        && !shopAccount.getAccount().getId().toString().equals(user.getId())
                        && RoleService.hasCommonRole(shopAccount.getRoleCode(), userRoleCode))
                .map(_shopMapper::toSwitchAccountResponse)
                .toList();
    }

    @Transactional
    public void updateAll(UserHeader user, Shop shop, List<ShopAccountRoleRequest> requests) {
        Map<UUID, String> roleCodes = ShopAccountServiceExtension.toRoleCodes(requests);
        Map<UUID, ShopAccount> newAccounts = new HashMap<>();

        for (ShopAccount shopAccount : _shopAccountRepository.findByIdShopIdOrderByCreatedAt(shop.getId())) {
            UUID accountId = shopAccount.getId().getAccountId();
            String roleCode = roleCodes.remove(accountId);
            if (shopAccount.getRoleCode().equals(roleCode)) {
                continue;
            }

            String oldInfo = ShopAccountServiceExtension.toHistoryInfo(shopAccount);

            if (roleCode == null) {
                _shopAccountRepository.delete(shopAccount);
                _actionHistoryService.create(user, shop, ETypeReference.SHOP, ActionMessage.DELETE, oldInfo);
                continue;
            }

            shopAccount.setRoleCode(roleCode);
            _shopAccountRepository.save(shopAccount);
            _actionHistoryService.create(user, shop, ETypeReference.SHOP, ActionMessage.UPDATE,
                    ActionHistoryServiceExtension.toUpdateDetail(oldInfo,
                            ShopAccountServiceExtension.toHistoryInfo(shopAccount)));
        }

        for (Account account : _accountRepository.findAllById(roleCodes.keySet())) {
            newAccounts.put(account.getId(), ShopAccount.builder()
                    .id(new ShopAccountId(shop.getId(), account.getId()))
                    .account(account)
                    .roleCode(roleCodes.get(account.getId()))
                    .build());
        }
        if (newAccounts.size() != roleCodes.size()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.ACCOUNT_NOT_FOUND);
        }

        for (UUID accountId : roleCodes.keySet()) {
            ShopAccount shopAccount = newAccounts.get(accountId);
            _shopAccountRepository.save(shopAccount);
            _actionHistoryService.create(user, shop, ETypeReference.SHOP, ActionMessage.CREATE,
                    ShopAccountServiceExtension.toHistoryInfo(shopAccount));
        }

        try {
            _shopAccountRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.SHOP_ACCOUNT_EXISTS);
        }
    }

    public static class ShopAccountServiceExtension {
        private ShopAccountServiceExtension() {
        }

        public static Map<UUID, String> toRoleCodes(List<ShopAccountRoleRequest> requests) {
            Map<UUID, String> roleCodes = new LinkedHashMap<>();
            for (ShopAccountRoleRequest request : requests) {
                RoleService.checkRoleCode(request.getRoleCode());
                if (roleCodes.put(request.getAccountId(), request.getRoleCode()) != null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.SHOP_ACCOUNT_DUPLICATED);
                }
            }
            return roleCodes;
        }

        public static String toHistoryInfo(ShopAccount shopAccount) {
            String roles = Arrays.stream(ERole.values())
                    .filter(role -> RoleService.hasRole(shopAccount.getRoleCode(), role))
                    .map(ERole::getComment)
                    .collect(Collectors.joining(", "));

            return String.join("\n",
                    "Tài khoản: " + shopAccount.getAccount().getPhone(),
                    "Role: " + (roles.isEmpty() ? "Không có" : roles));
        }
    }
}

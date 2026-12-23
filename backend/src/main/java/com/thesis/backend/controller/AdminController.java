package com.thesis.backend.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.thesis.backend.dto.account.request.AccountCreateRequest;
import com.thesis.backend.dto.account.request.AccountUpdateActiveRequest;
import com.thesis.backend.dto.account.request.AccountUpdateRoleRequest;
import com.thesis.backend.dto.account.response.AccountResponse;
import com.thesis.backend.dto.shop.request.ShopCreateRequest;
import com.thesis.backend.dto.shop.response.ShopResponse;
import com.thesis.backend.service.account.AdminService;
import com.thesis.backend.service.shop.ShopService;
import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.TableFilterRequest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController extends BaseController {
    private final AdminService _adminService;
    private final ShopService _shopService;

    @PostMapping("/account/search")
    public ResponseEntity<PagedResponse<AccountResponse>> searchAccount(
            @Valid @RequestBody TableFilterRequest request) {
        return ResponseEntity.ok(_adminService.search(getUserHeader(), request));
    }

    @PostMapping("/account")
    public ResponseEntity<AccountResponse> createAccount(@Valid @RequestBody AccountCreateRequest request) {
        return ResponseEntity.ok(_adminService.create(getUserHeader(), request));
    }

    @DeleteMapping("/account/{id}")
    public ResponseEntity<Boolean> deleteAccount(@PathVariable UUID id) {
        return ResponseEntity.ok(_adminService.delete(getUserHeader(), id));
    }

    @PatchMapping("/account/{id}/active")
    public ResponseEntity<Boolean> updateAccountActive(
            @PathVariable UUID id,
            @Valid @RequestBody AccountUpdateActiveRequest request) {
        return ResponseEntity.ok(_adminService.updateActive(getUserHeader(), id, request));
    }

    @PatchMapping("/account/{id}/role")
    public ResponseEntity<Boolean> updateAccountRole(
            @PathVariable UUID id,
            @Valid @RequestBody AccountUpdateRoleRequest request) {
        return ResponseEntity.ok(_adminService.updateRole(getUserHeader(), id, request));
    }

    @PostMapping("/shop/search")
    public ResponseEntity<PagedResponse<ShopResponse>> searchShop(@Valid @RequestBody TableFilterRequest request) {
        return ResponseEntity.ok(_shopService.searchAll(getUserHeader(), request));
    }

    @PostMapping("/shop")
    public ResponseEntity<ShopResponse> createShop(@Valid @RequestBody ShopCreateRequest request) {
        return ResponseEntity.ok(_shopService.create(getUserHeader(), request));
    }
}

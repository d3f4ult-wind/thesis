package com.thesis.backend.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.thesis.backend.dto.account.request.AccountCreateRequest;
import com.thesis.backend.dto.account.request.AccountUpdateActiveRequest;
import com.thesis.backend.dto.account.request.AccountUpdateRequest;
import com.thesis.backend.dto.account.response.AccountResponse;
import com.thesis.backend.dto.errorlog.request.ErrorLogResolveRequest;
import com.thesis.backend.dto.errorlog.response.ErrorLogResponse;
import com.thesis.backend.dto.history.response.ActionHistoryResponse;
import com.thesis.backend.dto.shop.request.ShopCreateRequest;
import com.thesis.backend.dto.shop.request.ShopUpdateAdminRequest;
import com.thesis.backend.dto.shop.response.ShopAccountResponse;
import com.thesis.backend.dto.shop.response.ShopResponse;
import com.thesis.backend.service.account.AdminService;
import com.thesis.backend.service.errorlog.ErrorLogService;
import com.thesis.backend.service.history.ActionHistoryService;
import com.thesis.backend.service.shop.ShopAccountService;
import com.thesis.backend.service.shop.ShopService;
import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.TableFilterRequest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Địa chỉ API của quản trị viên: tài khoản, cửa hàng, nhật ký, lỗi hệ thống.
 * Mỗi service đều gọi checkAdmin trước khi làm, nên người bán gọi thẳng vào đây cũng bị từ chối.
 */
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController extends BaseController {
    private final AdminService _adminService;
    private final ShopService _shopService;
    private final ShopAccountService _shopAccountService;
    private final ActionHistoryService _actionHistoryService;
    private final ErrorLogService _errorLogService;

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

    @PatchMapping("/account/{id}")
    public ResponseEntity<AccountResponse> updateAccount(
            @PathVariable UUID id,
            @Valid @RequestBody AccountUpdateRequest request) {
        return ResponseEntity.ok(_adminService.update(getUserHeader(), id, request));
    }

    @PostMapping("/shop/search")
    public ResponseEntity<PagedResponse<ShopResponse>> searchShop(@Valid @RequestBody TableFilterRequest request) {
        return ResponseEntity.ok(_shopService.searchAll(getUserHeader(), request));
    }

    @PostMapping("/shop")
    public ResponseEntity<ShopResponse> createShop(@Valid @RequestBody ShopCreateRequest request) {
        return ResponseEntity.ok(_shopService.create(getUserHeader(), request));
    }

    @PatchMapping("/shop/{id}")
    public ResponseEntity<ShopResponse> updateShop(
            @PathVariable UUID id,
            @Valid @RequestBody ShopUpdateAdminRequest request) {
        return ResponseEntity.ok(_shopService.updateAdmin(getUserHeader(), id, request));
    }

    @DeleteMapping("/shop/{id}")
    public ResponseEntity<Boolean> deleteShop(@PathVariable UUID id) {
        return ResponseEntity.ok(_shopService.delete(getUserHeader(), id));
    }

    @GetMapping("/shop/{id}/account")
    public ResponseEntity<List<ShopAccountResponse>> getShopAccounts(@PathVariable UUID id) {
        return ResponseEntity.ok(_shopAccountService.getAll(getUserHeader(), id));
    }

    /** Nhật ký về tài khoản và cửa hàng: ai tạo, ai khoá, ai đặt lại mật khẩu, tài khoản nào đang bị dò. */
    @PostMapping("/history/search")
    public ResponseEntity<PagedResponse<ActionHistoryResponse>> searchHistory(
            @Valid @RequestBody TableFilterRequest request) {
        return ResponseEntity.ok(_actionHistoryService.searchAdmin(getUserHeader(), request));
    }

    @PostMapping("/error-log/search")
    public ResponseEntity<PagedResponse<ErrorLogResponse>> searchErrorLog(
            @Valid @RequestBody TableFilterRequest request) {
        return ResponseEntity.ok(_errorLogService.search(getUserHeader(), request));
    }

    @PatchMapping("/error-log/{id}/resolved")
    public ResponseEntity<ErrorLogResponse> updateErrorLogResolved(
            @PathVariable UUID id,
            @Valid @RequestBody ErrorLogResolveRequest request) {
        return ResponseEntity.ok(_errorLogService.updateResolved(getUserHeader(), id, request));
    }
}

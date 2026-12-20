package com.thesis.backend.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.thesis.backend.dto.account.request.AccountCreateRequest;
import com.thesis.backend.dto.account.request.AccountUpdateActiveRequest;
import com.thesis.backend.dto.account.request.AccountUpdateRoleRequest;
import com.thesis.backend.dto.account.response.AccountResponse;
import com.thesis.backend.service.account.AccountService;
import com.thesis.backend.service.account.AdminService;
import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.TableFilterRequest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/account")
@RequiredArgsConstructor
public class AccountController extends BaseController {
    private final AccountService _accountService;
    private final AdminService _adminService;

    @PostMapping("/search")
    public ResponseEntity<PagedResponse<AccountResponse>> search(@Valid @RequestBody TableFilterRequest request) {
        return ResponseEntity.ok(_adminService.search(getUserHeader(), request));
    }

    @PostMapping
    public ResponseEntity<AccountResponse> create(@Valid @RequestBody AccountCreateRequest request) {
        return ResponseEntity.ok(_adminService.create(getUserHeader(), request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Boolean> delete(@PathVariable UUID id) {
        return ResponseEntity.ok(_adminService.delete(getUserHeader(), id));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccountResponse> get(@PathVariable UUID id) {
        return ResponseEntity.ok(_accountService.get(id));
    }

    @PatchMapping("/{id}/active")
    public ResponseEntity<Boolean> updateActive(
            @PathVariable UUID id,
            @Valid @RequestBody AccountUpdateActiveRequest request) {
        return ResponseEntity.ok(_adminService.updateActive(getUserHeader(), id, request));
    }

    @PatchMapping("/{id}/role")
    public ResponseEntity<Boolean> updateRole(
            @PathVariable UUID id,
            @Valid @RequestBody AccountUpdateRoleRequest request) {
        return ResponseEntity.ok(_adminService.updateRole(getUserHeader(), id, request));
    }
}

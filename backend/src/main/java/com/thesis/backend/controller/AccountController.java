package com.thesis.backend.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.thesis.backend.dto.account.response.AccountResponse;
import com.thesis.backend.service.account.AccountService;
import com.thesis.backend.shared.controller.BaseController;

import lombok.RequiredArgsConstructor;

/** Địa chỉ API xem thông tin của chính mình. Tạo và sửa tài khoản nằm ở AdminController. */
@RestController
@RequestMapping("/account")
@RequiredArgsConstructor
public class AccountController extends BaseController {
    private final AccountService _accountService;

    @GetMapping("/{id}")
    public ResponseEntity<AccountResponse> get(@PathVariable UUID id) {
        return ResponseEntity.ok(_accountService.get(getUserHeader(), id));
    }
}

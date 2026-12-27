package com.thesis.backend.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.thesis.backend.dto.account.request.CreateAccountRequest;
import com.thesis.backend.dto.account.request.ResetPasswordRequest;
import com.thesis.backend.dto.account.request.ResetPinRequest;
import com.thesis.backend.dto.account.request.UpdateAccountRequest;
import com.thesis.backend.dto.account.response.AccountResponse;
import com.thesis.backend.service.account.AccountService;
import com.thesis.backend.service.auth.AuthService;
import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.shared.controller.UserHeader;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * API QUẢN LÝ TÀI KHOẢN – chỉ ADMIN (config/SecurityConfig: /api/admin/** cần ROLE_ADMIN).
 * Chuyển từ AdminUserController của bản gốc; ĐƯỜNG DẪN GIỮ NGUYÊN /api/admin/users (REFACTOR.md R14),
 * chỉ khác: {id} là UUID, "username" thay bằng "phone".
 *
 *   GET  /api/admin/users                      danh sách
 *   POST /api/admin/users                      tạo (201)
 *   PUT  /api/admin/users/{id}                 sửa tên / vai trò / khoá
 *   POST /api/admin/users/{id}/reset-password  đặt lại mật khẩu (204)
 *   POST /api/admin/users/{id}/reset-pin       đặt lại PIN (204)
 */
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminAccountController extends BaseController {
    private final AccountService _accountService;
    private final AuthService _authService;

    @GetMapping
    public List<AccountResponse> list() {
        return _accountService.listAccounts();
    }

    // @ResponseStatus(CREATED): tạo thành công trả mã 201.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse create(@Valid @RequestBody CreateAccountRequest req) {
        return _accountService.createAccount(req);
    }

    /** me = ADMIN đang thao tác – để chặn tự khoá mình (CANNOT_DEACTIVATE_SELF). */
    // @PathVariable: lấy {id} trên đường dẫn; Spring tự đổi chuỗi sang UUID (sai định dạng -> 400 INVALID_PARAM).
    @PutMapping("/{id}")
    public AccountResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateAccountRequest req,
                                  @AuthenticationPrincipal UserHeader me) {
        return _accountService.updateAccount(id, req, me.accountId());
    }

    @PostMapping("/{id}/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@PathVariable UUID id, @Valid @RequestBody ResetPasswordRequest req) {
        AccountResponse account = _accountService.resetPassword(id, req.newPassword());
        // Người đó có thể đang bị khoá đăng nhập vì gõ sai mật khẩu cũ nhiều lần -> bỏ khoá luôn (25/12/2026).
        _authService.unlockLogin(account.phone());
    }

    @PostMapping("/{id}/reset-pin")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPin(@PathVariable UUID id, @Valid @RequestBody ResetPinRequest req) {
        _accountService.resetPin(id, req.newPin());
        _authService.unlockPin(id);   // bỏ khoá đổi người bằng PIN nếu đang bị khoá
    }
}

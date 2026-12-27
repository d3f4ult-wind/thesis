package com.thesis.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.thesis.backend.dto.auth.request.ChangePasswordRequest;
import com.thesis.backend.dto.auth.request.ChangePinRequest;
import com.thesis.backend.dto.auth.request.LoginRequest;
import com.thesis.backend.dto.auth.request.SwitchRequest;
import com.thesis.backend.dto.auth.response.LoginResponse;
import com.thesis.backend.dto.auth.response.MeResponse;
import com.thesis.backend.dto.auth.response.SwitchResponse;
import com.thesis.backend.dto.auth.response.SwitchableUser;
import com.thesis.backend.service.account.AccountService;
import com.thesis.backend.service.auth.AuthService;
import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.shared.controller.UserHeader;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * API ĐĂNG NHẬP & "TÔI" – mọi đường dẫn bắt đầu /api/auth (bộ khung).
 *
 * Bảng đổi đường dẫn so với bản gốc (REFACTOR.md mục 6):
 *   POST /login (form)          -> POST /api/auth/login (JSON)       – không cần đăng nhập
 *   (mới)                       -> POST /api/auth/refresh            – không cần đăng nhập (dùng cookie)
 *   POST /logout                -> POST /api/auth/logout             – không cần đăng nhập
 *   GET  /api/me                -> GET  /api/auth/me
 *   POST /api/me/password       -> POST /api/auth/me/password
 *   POST /api/me/pin            -> POST /api/auth/me/pin
 *   GET  /api/session/users     -> GET  /api/auth/switchable-users
 *   POST /api/session/switch    -> POST /api/auth/switch
 *   GET  /api/csrf              -> bỏ (JWT gửi bằng header Authorization nên không cần CSRF token – R12)
 * Quyền: xem config/SecurityConfig (login / refresh / logout mở tự do; còn lại chỉ cần đã đăng nhập, mọi vai trò).
 */
// @RestController: lớp nhận yêu cầu HTTP, giá trị trả về tự đổi thành JSON.
// @RequestMapping("/api/auth"): tiền tố đường dẫn chung cho mọi hàm trong lớp.
// (Bộ khung ghi "/auth" nhưng SecurityConfig mở "/api/auth/**" – đã thống nhất về /api/auth, REFACTOR.md mục 3.)
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController extends BaseController {
    private final AuthService _authService;
    private final AccountService _accountService;

    /**
     * Đăng nhập. Ví dụ: {"phone":"0900000002","password":"me123","rememberMe":true} -> {"access_token":"eyJ..."}
     * (kèm cookie refresh_token). Sai -> 401 BAD_CREDENTIALS / ACCOUNT_DISABLED; sai nhiều lần -> 429 LOGIN_BLOCKED.
     */
    // @Valid: kiểm tra các ràng buộc (@NotBlank…) trong LoginRequest trước khi vào hàm.
    // @RequestBody: đọc JSON trong thân yêu cầu thành đối tượng Java.
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest, HttpServletResponse response) {
        return ResponseEntity.ok(_authService.login(request, httpRequest, response));
    }

    /** Lấy access token mới bằng cookie refresh_token. Hết phiên -> 401 REFRESH_INVALID. */
    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(HttpServletRequest request, HttpServletResponse response) {
        return ResponseEntity.ok(_authService.refresh(request, response));
    }

    /** Đăng xuất (xoá phiên + cookie). Trả 204 No Content. */
    // @ResponseStatus(NO_CONTENT): thành công thì trả mã 204, không có thân.
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        _authService.logout(request, response);
    }

    /**
     * Người đang đăng nhập. Ví dụ: {"userId":"...","phone":"0900000002","displayName":"Mẹ","role":"OWNER","sellerId":2}
     */
    // @AuthenticationPrincipal: Spring truyền vào "người đang đăng nhập" mà middleware/JwtAuthFilter đã đặt.
    @GetMapping("/me")
    public MeResponse me(@AuthenticationPrincipal UserHeader me) {
        return MeResponse.from(me);
    }

    /**
     * Tự đổi mật khẩu (phải nhập đúng mật khẩu hiện tại – sai thì 400 WRONG_PASSWORD).
     * (25/12/2026) Đổi xong thì MỌI máy khác đang đăng nhập tài khoản này bị đăng xuất. Riêng máy đang dùng nhận
     * access token mới trong phần trả về: {"access_token":"eyJ..."} – giao diện phải lưu lại.
     */
    @PostMapping("/me/password")
    public LoginResponse changePassword(@AuthenticationPrincipal UserHeader me,
                                        @Valid @RequestBody ChangePasswordRequest req,
                                        HttpServletRequest request, HttpServletResponse response) {
        _accountService.changeOwnPassword(me.accountId(), req.currentPassword(), req.newPassword());
        return _authService.renewSession(me.accountId(), request, response);
    }

    /** Tự đổi PIN (ADMIN không dùng PIN -> 400 PIN_NOT_ALLOWED). Các máy khác bị đăng xuất, giống đổi mật khẩu. */
    @PostMapping("/me/pin")
    public LoginResponse changePin(@AuthenticationPrincipal UserHeader me,
                                   @Valid @RequestBody ChangePinRequest req,
                                   HttpServletRequest request, HttpServletResponse response) {
        _accountService.changeOwnPin(me.accountId(), req.currentPassword(), req.newPin());
        return _authService.renewSession(me.accountId(), request, response);
    }

    /** Danh sách người có thể đổi sang bằng PIN (đang hoạt động, không phải ADMIN, có PIN). */
    @GetMapping("/switchable-users")
    public List<SwitchableUser> switchableUsers() {
        return _authService.switchableUsers();
    }

    /**
     * Đổi người bằng PIN. Ví dụ: {"userId":"00000000-0000-0000-0000-000000000002","pin":"2222"}
     * -> {"access_token":"eyJ...","me":{...Mẹ...}}. Sai -> 403 PIN_INVALID; PIN của Mẹ bị gõ sai 5 lần -> 429 PIN_BLOCKED.
     */
    @PostMapping("/switch")
    public SwitchResponse switchUser(@Valid @RequestBody SwitchRequest req,
                                     HttpServletRequest request, HttpServletResponse response) {
        return _authService.switchAccount(req, request, response);
    }
}

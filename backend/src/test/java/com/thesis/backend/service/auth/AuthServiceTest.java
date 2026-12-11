package com.thesis.backend.service.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import com.thesis.backend.config.AppProperties;
import com.thesis.backend.dto.auth.request.LoginRequest;
import com.thesis.backend.dto.auth.request.SwitchRequest;
import com.thesis.backend.dto.auth.response.LoginResponse;
import com.thesis.backend.dto.auth.response.SwitchResponse;
import com.thesis.backend.entity.account.Account;
import com.thesis.backend.entity.account.Role;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.service.cache.CacheService;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.encrypt.Encrypt;
import com.thesis.backend.shared.exception.ApiException;

import jakarta.servlet.http.Cookie;
import tools.jackson.databind.json.JsonMapper;

/**
 * UNIT TEST: đăng nhập / làm mới phiên / đổi người bằng PIN (D15) – AuthService.
 *
 * Bốn ca đầu chuyển từ auth/UserSwitchServiceTest của bản gốc (đúng PIN, sai PIN, không đổi sang ADMIN /
 * người bị khoá, khoá sau 5 lần sai). Bản gốc đếm sai PIN trong HttpSession; nay đếm trong CacheService
 * theo cookie refresh_token (= "phiên trình duyệt") – xem REFACTOR.md R11.
 * Ba ca sau kiểm tra phần JWT mới viết khi refactor (đăng nhập, sai mật khẩu, refresh khi tài khoản bị khoá).
 *
 * Không cần CSDL: AccountRepository là mock; CacheService và JWTService là đối tượng THẬT;
 * yêu cầu / phản hồi HTTP dùng MockHttpServletRequest / MockHttpServletResponse của Spring Test.
 */
class AuthServiceTest {
    private static final String PHIEN = "tok-may-ban-hang";   // giá trị cookie refresh_token của máy bán hàng

    private final AccountRepository repo = mock(AccountRepository.class);
    private final CacheService cache = new CacheService(JsonMapper.builder().build());
    private final JWTService jwt = new JWTService();
    // AppProperties(initialAccount, pin, report, shop): chỉ cần cấu hình PIN – sai 5 lần khoá 5 phút.
    private final AppProperties props = new AppProperties(null, new AppProperties.Pin(5, 5), null, null);
    private final AuthService service = new AuthService(repo, jwt, cache, props);

    private final UUID boId = UUID.randomUUID();
    private final UUID meId = UUID.randomUUID();
    private final Account bo = account(boId, "0900000001", "Bố", Role.OWNER, "bo123", "1111", true);
    private final Account me = account(meId, "0900000002", "Mẹ", Role.OWNER, "me123", "2222", true);

    AuthServiceTest() {
        // JWTService đọc khoá bí mật bằng @Value; ngoài Spring thì gán thẳng vào trường private.
        ReflectionTestUtils.setField(jwt, "jwtSecret", "khoa-bi-mat-chi-dung-cho-unit-test-0123456789");
        when(repo.findById(boId)).thenReturn(Optional.of(bo));
        when(repo.findById(meId)).thenReturn(Optional.of(me));
    }

    /** Băm BCrypt(12) khá chậm (~0,3 giây) -> nhớ kết quả để các ca test chạy nhanh. */
    private static final Map<String, String> HASHES = new ConcurrentHashMap<>();

    private static String hash(String raw) {
        // computeIfAbsent: chưa có thì tính bằng Encrypt.encode rồi lưu lại; có rồi thì lấy ra dùng.
        return HASHES.computeIfAbsent(raw, Encrypt::encode);
    }

    private static Account account(UUID id, String phone, String name, Role role, String password, String pin,
                                   boolean active) {
        return Account.builder().id(id).phone(phone).displayName(name).roleCode(role.code())
                .pwHashed(hash(password)).pinHashed(pin == null ? null : hash(pin))
                .isActive(active).sellerId(role == Role.ADMIN ? null : 1L).build();
    }

    /** Máy bán hàng đang đăng nhập bằng tài khoản của Bố (cookie refresh_token = PHIEN). */
    private MockHttpServletRequest requestFromCounter() {
        cache.set("refresh_token:" + PHIEN, new AuthService.RefreshSession(boId, true), Duration.ofDays(7));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("refresh_token", PHIEN));
        return request;
    }

    private UserHeader boHeader() {
        return UserHeader.from(bo);
    }

    // ===================== chuyển từ UserSwitchServiceTest =====================

    @Test
    void switchWithCorrectPinReturnsTokenOfNewUserAndRebindsSession() {
        SwitchResponse res = service.switchAccount(new SwitchRequest(meId, "2222"), boHeader(),
                requestFromCounter(), new MockHttpServletResponse());

        assertThat(res.me().displayName()).isEqualTo("Mẹ");
        assertThat(res.me().role()).isEqualTo(Role.OWNER);
        // Token mới là của Mẹ
        assertThat(jwt.extractAllClaims(res.accessToken()).get("id", String.class)).isEqualTo(meId.toString());
        // Phiên của máy (cookie cũ) giờ trỏ sang Mẹ -> refresh sau này ra token của Mẹ
        AuthService.RefreshSession session = cache.get("refresh_token:" + PHIEN);
        assertThat(session.accountId()).isEqualTo(meId);
        assertThat(session.rememberMe()).isTrue();
    }

    @Test
    void wrongPinIsRejected() {
        assertThatThrownBy(() -> service.switchAccount(new SwitchRequest(meId, "9999"), boHeader(),
                requestFromCounter(), new MockHttpServletResponse()))
                .isInstanceOf(ApiException.class).hasMessageContaining("PIN không đúng");
    }

    @Test
    void cannotSwitchToAdminOrInactiveUser() {
        UUID adminId = UUID.randomUUID();
        UUID nghiId = UUID.randomUUID();
        when(repo.findById(adminId)).thenReturn(Optional.of(
                account(adminId, "0900000000", "Admin", Role.ADMIN, "admin123", null, true)));
        when(repo.findById(nghiId)).thenReturn(Optional.of(
                account(nghiId, "0900000007", "Nhân viên nghỉ", Role.STAFF, "nv123456", "4444", false)));
        MockHttpServletRequest request = requestFromCounter();

        assertThatThrownBy(() -> service.switchAccount(new SwitchRequest(adminId, "0000"), boHeader(), request,
                new MockHttpServletResponse())).hasMessageContaining("PIN không đúng");
        assertThatThrownBy(() -> service.switchAccount(new SwitchRequest(nghiId, "4444"), boHeader(), request,
                new MockHttpServletResponse())).hasMessageContaining("PIN không đúng");
    }

    @Test
    void blockedAfterFiveWrongPins() {
        MockHttpServletRequest request = requestFromCounter();
        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> service.switchAccount(new SwitchRequest(meId, "0000"), boHeader(), request,
                    new MockHttpServletResponse())).isInstanceOf(ApiException.class);
        }
        // Lần thứ 6 dù đúng PIN vẫn bị chặn (khoá 5 phút theo phiên trình duyệt)
        assertThatThrownBy(() -> service.switchAccount(new SwitchRequest(meId, "2222"), boHeader(), request,
                new MockHttpServletResponse())).hasMessageContaining("quá nhiều lần");
    }

    // ===================== phần JWT mới (REFACTOR.md R08) =====================

    @Test
    void loginReturnsAccessTokenAndRememberedRefreshCookie() {
        when(repo.findByPhone("0900000002")).thenReturn(Optional.of(me));
        LoginRequest req = new LoginRequest();
        req.setPhone("0900000002");
        req.setPassword("me123");
        req.setRememberMe(true);
        MockHttpServletResponse response = new MockHttpServletResponse();

        LoginResponse res = service.login(req, response);

        assertThat(jwt.extractAllClaims(res.getAccessToken()).get("id", String.class)).isEqualTo(meId.toString());
        String setCookie = response.getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookie).contains("refresh_token=", "HttpOnly", "Path=/api/auth", "Max-Age=604800");
    }

    @Test
    void loginWithWrongPasswordIsRejected() {
        when(repo.findByPhone("0900000002")).thenReturn(Optional.of(me));
        LoginRequest req = new LoginRequest();
        req.setPhone("0900000002");
        req.setPassword("sai-mat-khau");

        // isInstanceOfSatisfying: đúng kiểu ApiException VÀ thoả điều kiện kiểm tra thêm.
        assertThatThrownBy(() -> service.login(req, new MockHttpServletResponse()))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("BAD_CREDENTIALS"));
    }

    @Test
    void refreshIsRejectedAndSessionDroppedWhenAccountWasDisabled() {
        MockHttpServletRequest request = requestFromCounter();
        bo.setIsActive(false);   // ADMIN vừa khoá tài khoản của Bố

        assertThatThrownBy(() -> service.refresh(request, new MockHttpServletResponse()))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("ACCOUNT_DISABLED"));
        assertThat((Object) cache.get("refresh_token:" + PHIEN)).isNull();
    }
}

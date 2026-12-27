package com.thesis.backend.service.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;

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
import com.thesis.backend.entity.activity.ActivityAction;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.service.activity.ActivityLogService;
import com.thesis.backend.service.cache.CacheService;
import com.thesis.backend.shared.encrypt.Encrypt;
import com.thesis.backend.shared.exception.ApiException;

import jakarta.servlet.http.Cookie;
import tools.jackson.databind.json.JsonMapper;

/**
 * UNIT TEST: đăng nhập / làm mới phiên / đổi người bằng PIN (D15) – AuthService.
 *
 * Bốn ca đầu chuyển từ auth/UserSwitchServiceTest của bản gốc (đúng PIN, sai PIN, không đổi sang ADMIN /
 * người bị khoá, khoá sau 5 lần sai).
 * Ba ca sau kiểm tra phần JWT mới viết khi refactor (đăng nhập, sai mật khẩu, refresh khi tài khoản bị khoá).
 * Các ca cuối (25/12/2026) đóng vai KẺ DÒ: đổi cookie, đăng nhập lại, xen PIN đúng của mình, gửi nhiều yêu cầu cùng lúc –
 * trước khi sửa thì cả bốn cách đều dò PIN được không giới hạn.
 *
 * Không cần CSDL: AccountRepository là mock; CacheService và JWTService là đối tượng THẬT;
 * yêu cầu / phản hồi HTTP dùng MockHttpServletRequest / MockHttpServletResponse của Spring Test.
 */
class AuthServiceTest {
    private static final String PHIEN = "tok-may-ban-hang";   // giá trị cookie refresh_token của máy bán hàng

    private final AccountRepository repo = mock(AccountRepository.class);
    private final CacheService cache = new CacheService(JsonMapper.builder().build());
    private final JWTService jwt = new JWTService();
    // AppProperties(initialAccount, pin, login, report, shop): PIN sai 5 lần khoá 5 phút; đăng nhập sai 5 lần khoá 5 phút.
    private final AppProperties props = new AppProperties(null, new AppProperties.Pin(5, 5),
            new AppProperties.Login(5, 5, 30, 50), null, null);
    private final ActivityLogService activityLog = mock(ActivityLogService.class);
    private final AuthService service =
            new AuthService(repo, jwt, cache, props, new AttemptLimiter(cache), activityLog);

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
        cache.set("refresh_token:" + PHIEN,
                new AuthService.RefreshSession(boId, true, 0, System.currentTimeMillis()), Duration.ofDays(7));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("refresh_token", PHIEN));
        return request;
    }

    /** Viết gọn: thử đổi sang một người bằng một PIN. */
    private SwitchResponse switchTo(UUID id, String pin, MockHttpServletRequest request) {
        return service.switchAccount(new SwitchRequest(id, pin), request, new MockHttpServletResponse());
    }

    /** Viết gọn: đăng nhập từ một địa chỉ máy. */
    private LoginResponse login(String phone, String password, String ip) {
        LoginRequest req = new LoginRequest();
        req.setPhone(phone);
        req.setPassword(password);
        MockHttpServletRequest http = new MockHttpServletRequest();
        http.setRemoteAddr(ip);
        return service.login(req, http, new MockHttpServletResponse());
    }

    /** Chạy một việc, trả về mã lỗi nó ném ra; chạy êm thì trả về "OK". */
    private static String codeOf(Runnable action) {
        try {
            action.run();
            return "OK";
        } catch (ApiException e) {
            return e.getCode();
        }
    }

    // ===================== chuyển từ UserSwitchServiceTest =====================

    @Test
    void switchWithCorrectPinReturnsTokenOfNewUserAndRebindsSession() {
        SwitchResponse res = switchTo(meId, "2222", requestFromCounter());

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
        assertThatThrownBy(() -> switchTo(meId, "9999", requestFromCounter()))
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

        assertThatThrownBy(() -> switchTo(adminId, "0000", request)).hasMessageContaining("PIN không đúng");
        assertThatThrownBy(() -> switchTo(nghiId, "4444", request)).hasMessageContaining("PIN không đúng");
    }

    @Test
    void blockedAfterFiveWrongPins() {
        MockHttpServletRequest request = requestFromCounter();
        for (int i = 0; i < 5; i++) {
            assertThat(codeOf(() -> switchTo(meId, "0000", request))).isEqualTo("PIN_INVALID");
        }
        // Lần thứ 6 dù đúng PIN vẫn bị chặn 5 phút, và nhật ký có đúng một dòng "khoá vì sai PIN".
        assertThatThrownBy(() -> switchTo(meId, "2222", request))
                .hasMessageContaining("quá nhiều lần").hasMessageContaining("5 phút");
        verify(activityLog, times(1)).recordSecurity(eq(ActivityAction.PIN_BLOCKED), eq(meId), eq("Mẹ"), any());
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

        LoginResponse res = service.login(req, new MockHttpServletRequest(), response);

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
        assertThatThrownBy(() -> service.login(req, new MockHttpServletRequest(), new MockHttpServletResponse()))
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

    // ===================== chống dò PIN / mật khẩu, thêm 25/12/2026 (NHAT_KY_SUA_LOI.md, lỗi số 3 + phần 2) =====================

    /** Kẻ dò đổi cookie mỗi lần thử: trước đây mỗi cookie mới là một bộ đếm mới, dò mãi không bị khoá. */
    @Test
    void changingCookieDoesNotResetPinCounter() {
        for (int i = 0; i < 5; i++) {
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setCookies(new Cookie("refresh_token", "cookie-bia-" + i));
            assertThat(codeOf(() -> switchTo(meId, "0000", request))).isEqualTo("PIN_INVALID");
        }
        assertThat(codeOf(() -> switchTo(meId, "2222", new MockHttpServletRequest()))).isEqualTo("PIN_BLOCKED");
    }

    /** Kẻ dò xen kẽ PIN ĐÚNG của chính mình (Bố) giữa các lần đoán PIN của Mẹ: trước đây mỗi lần đúng là đếm lại từ 0. */
    @Test
    void ownCorrectPinDoesNotResetCounterOfVictim() {
        MockHttpServletRequest request = requestFromCounter();
        for (int i = 0; i < 5; i++) {
            assertThat(codeOf(() -> switchTo(meId, "0000", request))).isEqualTo("PIN_INVALID");
            assertThat(codeOf(() -> switchTo(boId, "1111", request))).isEqualTo("OK");
        }
        assertThat(codeOf(() -> switchTo(meId, "2222", request))).isEqualTo("PIN_BLOCKED");
        assertThat(codeOf(() -> switchTo(boId, "1111", request))).isEqualTo("OK");   // Bố không bị khoá oan theo
    }

    /** Gửi 30 yêu cầu CÙNG MỘT LÚC: chỉ tối đa 5 yêu cầu được so PIN thật, còn lại bị chặn. */
    @Test
    void parallelGuessesAreLimitedToo() {
        // parallel(): chạy các phần tử trên nhiều luồng cùng lúc.
        List<String> codes = IntStream.range(0, 30).parallel()
                .mapToObj(i -> codeOf(() -> switchTo(meId, "0000", new MockHttpServletRequest()))).toList();
        assertThat(codes.stream().filter("PIN_INVALID"::equals).count()).isLessThanOrEqualTo(5);
        assertThat(codes).containsOnly("PIN_INVALID", "PIN_BLOCKED");
    }

    /** Mẹ tự gõ sai 4 lần rồi gõ đúng -> đếm lại từ 0, không bị khoá oan. Đăng nhập đúng mật khẩu cũng mở khoá PIN. */
    @Test
    void ownerRecoversWithCorrectPinOrPassword() {
        when(repo.findByPhone("0900000002")).thenReturn(Optional.of(me));
        MockHttpServletRequest request = requestFromCounter();
        for (int i = 0; i < 4; i++) {
            codeOf(() -> switchTo(meId, "0000", request));
        }
        assertThat(codeOf(() -> switchTo(meId, "2222", request))).isEqualTo("OK");
        for (int i = 0; i < 5; i++) {
            codeOf(() -> switchTo(meId, "0000", request));
        }
        assertThat(codeOf(() -> switchTo(meId, "2222", request))).isEqualTo("PIN_BLOCKED");
        login("0900000002", "me123", "192.168.1.7");
        assertThat(codeOf(() -> switchTo(meId, "2222", request))).isEqualTo("OK");
    }

    /** Sai mật khẩu 5 lần từ một máy -> máy đó bị khoá (đúng mật khẩu cũng chưa vào được), nhưng máy khác của chủ vẫn vào được. */
    @Test
    void loginIsBlockedPerMachineAfterFiveFailures() {
        when(repo.findByPhone("0900000002")).thenReturn(Optional.of(me));
        for (int i = 0; i < 5; i++) {
            assertThat(codeOf(() -> login("0900000002", "doan-mo", "1.2.3.4"))).isEqualTo("BAD_CREDENTIALS");
        }
        assertThat(codeOf(() -> login("0900000002", "me123", "1.2.3.4"))).isEqualTo("LOGIN_BLOCKED");
        assertThat(codeOf(() -> login("0900000002", "me123", "192.168.1.7"))).isEqualTo("OK");
        verify(activityLog, times(1)).recordSecurity(eq(ActivityAction.LOGIN_BLOCKED), eq(meId), eq("Mẹ"), any());
    }

    /** SĐT không có tài khoản: cùng mã lỗi, và cũng bị đếm / khoá y như SĐT có thật, để không phân biệt được. */
    @Test
    void unknownPhoneLooksTheSameAsWrongPassword() {
        for (int i = 0; i < 5; i++) {
            assertThat(codeOf(() -> login("0999999999", "gi-cung-duoc", "1.2.3.4"))).isEqualTo("BAD_CREDENTIALS");
        }
        assertThat(codeOf(() -> login("0999999999", "gi-cung-duoc", "1.2.3.4"))).isEqualTo("LOGIN_BLOCKED");
    }

    /** Đổi mật khẩu ở máy này -> phiên đang mở ở máy khác không làm mới được nữa, phải đăng nhập lại. */
    @Test
    void refreshIsRejectedAfterPasswordChange() {
        MockHttpServletRequest request = requestFromCounter();
        bo.revokeSessions();   // việc mà AccountService làm khi đổi mật khẩu
        assertThat(codeOf(() -> service.refresh(request, new MockHttpServletResponse()))).isEqualTo("REFRESH_INVALID");
    }

    /** Đăng nhập đã quá 30 ngày -> dù ngày nào cũng dùng vẫn phải gõ lại mật khẩu. */
    @Test
    void sessionExpiresThirtyDaysAfterLogin() {
        MockHttpServletRequest request = requestFromCounter();
        long loginAt = System.currentTimeMillis() - Duration.ofDays(31).toMillis();
        cache.set("refresh_token:" + PHIEN, new AuthService.RefreshSession(boId, true, 0, loginAt), Duration.ofDays(7));
        assertThat(codeOf(() -> service.refresh(request, new MockHttpServletResponse()))).isEqualTo("REFRESH_INVALID");
    }
}

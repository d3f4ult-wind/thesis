package com.thesis.backend.service.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.account.request.AccountUpdateActiveRequest;
import com.thesis.backend.dto.account.request.AccountUpdateRequest;
import com.thesis.backend.dto.auth.request.AuthChangePasswordRequest;
import com.thesis.backend.dto.auth.request.AuthLoginRequest;
import com.thesis.backend.dto.auth.request.AuthSwitchRequest;
import com.thesis.backend.service.cache.CacheService;
import com.thesis.backend.shared.constant.CacheKey;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.support.DatabaseTest;

import jakarta.servlet.http.Cookie;

/** Đăng nhập, khoá khi gõ sai, đổi người bằng PIN, thu vé khi khoá tài khoản. */
class AuthServiceTest extends DatabaseTest {
    @Autowired
    private AuthService _authService;
    @Autowired
    private JWTService _jwtService;
    @Autowired
    private CacheService _cacheService;

    /** Một máy đang đăng nhập: vé 15 phút và thẻ dài ngày trong cookie. */
    private record Device(String accessToken, Cookie cookie) {
        String refreshToken() {
            return cookie.getValue();
        }
    }

    private Device login(String phone, String password, String ipAddress) {
        AuthLoginRequest request = new AuthLoginRequest();
        request.setPhone(phone);
        request.setPassword(password);
        MockHttpServletResponse response = new MockHttpServletResponse();
        String accessToken = _authService.login(request, ipAddress, response).getAccessToken();
        return new Device(accessToken, response.getCookie(CacheKey.AUTH_REFRESH_TOKEN));
    }

    private Device switchTo(UserHeader current, Device device, UserHeader target, String pin) {
        AuthSwitchRequest request = new AuthSwitchRequest();
        request.setAccountId(UUID.fromString(target.getId()));
        request.setPin(pin);
        MockHttpServletResponse response = new MockHttpServletResponse();
        String accessToken = _authService.switchAccount(current, request, device.refreshToken(),
                device.accessToken(), "10.0.0.1", response).getAccessToken();
        return new Device(accessToken, response.getCookie(CacheKey.AUTH_REFRESH_TOKEN));
    }

    private boolean isValid(Device device) {
        return _cacheService.get(CacheKey.AUTH_ACCESS_TOKEN + ":" + device.accessToken(), UUID.class) != null;
    }

    @Test
    @DisplayName("Cookie chứa thẻ dài ngày: JavaScript không đọc được, trang lạ không gửi kèm được")
    void protectsCookie() {
        UserHeader user = createAccount("Mẹ", STAFF_PASSWORD, STAFF_PIN);

        Cookie cookie = login(user.getPhone(), STAFF_PASSWORD, "10.0.0.1").cookie();

        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getSecure()).isTrue();
        assertThat(cookie.getPath()).isEqualTo("/auth");
        assertThat(cookie.getAttribute("SameSite")).isEqualTo("Strict");
    }

    @Test
    @DisplayName("Gõ sai mật khẩu 5 lần thì khoá máy đó, gõ đúng cũng phải chờ. Máy khác vẫn đăng nhập được")
    void blocksGuessingPasswords() {
        UserHeader user = createAccount("Mẹ", STAFF_PASSWORD, STAFF_PIN);
        for (int i = 0; i < 5; i++) {
            assertFails(HttpStatus.UNAUTHORIZED, () -> login(user.getPhone(), "sai mat khau", "10.0.0.2"));
        }

        assertFails(HttpStatus.TOO_MANY_REQUESTS, () -> login(user.getPhone(), STAFF_PASSWORD, "10.0.0.2"));
        assertThat(isValid(login(user.getPhone(), STAFF_PASSWORD, "10.0.0.3"))).isTrue();
    }

    @Test
    @DisplayName("Dò 20 mật khẩu cùng một lúc cũng chỉ được thử 5 lần")
    void countsParallelGuesses() throws Exception {
        UserHeader user = createAccount("Mẹ", STAFF_PASSWORD, STAFF_PIN);
        AtomicInteger compared = new AtomicInteger();

        runTogether(20, () -> {
            try {
                return login(user.getPhone(), "sai mat khau", "10.0.0.4");
            } catch (ResponseStatusException e) {
                // 401 nghĩa là mật khẩu đã được đem ra so, 429 nghĩa là bị chặn trước khi so
                if (e.getStatusCode() == HttpStatus.UNAUTHORIZED) {
                    compared.incrementAndGet();
                }
                throw e;
            }
        });

        assertThat(compared.get()).isEqualTo(5);
    }

    @Test
    @DisplayName("Mỗi thẻ dài ngày chỉ đổi được vé mới một lần")
    void rotatesRefreshToken() {
        UserHeader user = createAccount("Mẹ", STAFF_PASSWORD, STAFF_PIN);
        Device device = login(user.getPhone(), STAFF_PASSWORD, "10.0.0.1");

        _authService.refresh(device.refreshToken(), new MockHttpServletResponse());

        assertFails(HttpStatus.UNAUTHORIZED,
                () -> _authService.refresh(device.refreshToken(), new MockHttpServletResponse()));
    }

    @Test
    @DisplayName("Đổi người bằng PIN: vé mới mang tên người mới, vé của người cũ hết dùng được")
    void switchesByPin() {
        TestShop shop = createShop();
        Device staffDevice = login(shop.staff().getPhone(), STAFF_PASSWORD, "10.0.0.1");

        Device ownerDevice = switchTo(shop.staff(), staffDevice, shop.owner(), OWNER_PIN);

        assertThat(_jwtService.parseUser(ownerDevice.accessToken()).getName()).isEqualTo("Bố");
        assertThat(isValid(ownerDevice)).isTrue();
        assertThat(isValid(staffDevice)).isFalse();
    }

    @Test
    @DisplayName("Dò PIN sai 5 lần thì khoá, đăng nhập lại ở máy khác cũng không được đếm lại từ đầu")
    void blocksGuessingPins() {
        TestShop shop = createShop();
        Device first = login(shop.staff().getPhone(), STAFF_PASSWORD, "10.0.0.1");
        for (int i = 0; i < 5; i++) {
            assertFails(HttpStatus.FORBIDDEN, () -> switchTo(shop.staff(), first, shop.owner(), "0000"));
        }

        Device second = login(shop.staff().getPhone(), STAFF_PASSWORD, "10.0.0.9");
        assertFails(HttpStatus.TOO_MANY_REQUESTS, () -> switchTo(shop.staff(), second, shop.owner(), OWNER_PIN));
    }

    @Test
    @DisplayName("Không đổi sang được người của quán khác, kể cả biết PIN")
    void cannotSwitchToOtherShops() {
        TestShop shop = createShop();
        TestShop other = createShop();
        Device device = login(shop.staff().getPhone(), STAFF_PASSWORD, "10.0.0.1");

        assertFails(HttpStatus.FORBIDDEN, () -> switchTo(shop.staff(), device, other.owner(), OWNER_PIN));
    }

    @Test
    @DisplayName("Chỉ có vé 15 phút mà không có thẻ dài ngày thật thì không đổi người được")
    void switchNeedsRealRefreshToken() {
        TestShop shop = createShop();
        Device device = login(shop.staff().getPhone(), STAFF_PASSWORD, "10.0.0.1");
        // Tự sửa ngày đăng nhập nằm trong thẻ
        Cookie forged = new Cookie(CacheKey.AUTH_REFRESH_TOKEN,
                device.refreshToken().substring(0, device.refreshToken().lastIndexOf('_')) + "_9999999999");

        assertFails(HttpStatus.UNAUTHORIZED, () -> switchTo(shop.staff(), new Device(device.accessToken(), forged),
                shop.owner(), OWNER_PIN));
    }

    @Test
    @DisplayName("Đổi mật khẩu xong thì mọi máy khác bị thoát, máy đang dùng được phát vé mới")
    void changingPasswordLogsOutOtherDevices() {
        UserHeader user = createAccount("Mẹ", STAFF_PASSWORD, STAFF_PIN);
        Device otherDevice = login(user.getPhone(), STAFF_PASSWORD, "10.0.0.1");
        AuthChangePasswordRequest request = new AuthChangePasswordRequest();
        request.setCurrentPassword(STAFF_PASSWORD);
        request.setNewPassword("mat khau hoan toan moi");

        String accessToken = _authService.changePassword(user, request, new MockHttpServletResponse())
                .getAccessToken();

        assertThat(isValid(otherDevice)).isFalse();
        assertFails(HttpStatus.UNAUTHORIZED,
                () -> _authService.refresh(otherDevice.refreshToken(), new MockHttpServletResponse()));
        assertThat(_cacheService.get(CacheKey.AUTH_ACCESS_TOKEN + ":" + accessToken, UUID.class)).isNotNull();
    }

    @Test
    @DisplayName("Quản trị viên khoá tài khoản thì người đó mất quyền ngay, đặt lại mật khẩu thì hết bị khoá do gõ sai")
    void adminControlsAccounts() {
        UserHeader user = createAccount("Mẹ", STAFF_PASSWORD, STAFF_PIN);
        UUID id = UUID.fromString(user.getId());
        Device device = login(user.getPhone(), STAFF_PASSWORD, "10.0.0.1");

        AccountUpdateActiveRequest active = new AccountUpdateActiveRequest();
        active.setIsActive(false);
        _adminService.updateActive(admin(), id, active);
        assertThat(isValid(device)).isFalse();
        assertFails(HttpStatus.UNAUTHORIZED, () -> login(user.getPhone(), STAFF_PASSWORD, "10.0.0.1"));

        active.setIsActive(true);
        _adminService.updateActive(admin(), id, active);
        for (int i = 0; i < 5; i++) {
            assertFails(HttpStatus.UNAUTHORIZED, () -> login(user.getPhone(), "sai mat khau", "10.0.0.5"));
        }
        AccountUpdateRequest reset = new AccountUpdateRequest();
        reset.setName("Mẹ");
        reset.setPhone(user.getPhone());
        reset.setPassword("mat khau dat lai");
        _adminService.update(admin(), id, reset);

        assertThat(isValid(login(user.getPhone(), "mat khau dat lai", "10.0.0.5"))).isTrue();
    }
}

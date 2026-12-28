package com.thesis.backend.service.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.auth.request.AuthChangePasswordRequest;
import com.thesis.backend.dto.auth.request.AuthChangePinRequest;
import com.thesis.backend.dto.auth.request.AuthLoginRequest;
import com.thesis.backend.dto.auth.request.AuthSwitchRequest;
import com.thesis.backend.dto.auth.response.AuthLoginResponse;
import com.thesis.backend.dto.auth.response.AuthSwitchableResponse;
import com.thesis.backend.entity.account.Account;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.repository.shop.ShopAccountRepository;
import com.thesis.backend.service.auth.AttemptLimiter.Counter;
import com.thesis.backend.service.cache.CacheService;
import com.thesis.backend.service.history.ActionHistoryService;
import com.thesis.backend.shared.constant.ActionMessage;
import com.thesis.backend.shared.constant.CacheKey;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.constant.Expiration;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.ETypeReference;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * ĐĂNG NHẬP, ĐỔI NGƯỜI, ĐỔI MẬT KHẨU.
 *
 * Có hai loại vé:
 *   - Vé vào cửa (access token): gửi kèm mỗi yêu cầu, sống 15 phút. Giao diện giữ trong bộ nhớ, tắt trang là mất.
 *   - Thẻ dài ngày (refresh token): nằm trong cookie HttpOnly, code JavaScript không đọc được. Chỉ dùng để xin vé mới.
 * Cả hai đều ghi ở Redis, nên khoá tài khoản hay đổi mật khẩu là xoá vé ở Redis, máy kia bị thoát ngay.
 *
 * Các hàm ở đây không gắn @Transactional: so mật khẩu mất khoảng 0,3 giây, giữ kết nối database suốt lúc đó thì
 * bị gửi dồn dập là hết kết nối, cả quán không bán được hàng.
 */
@Service
@RequiredArgsConstructor
public class AuthService {
    /** Chuỗi băm giả. Số điện thoại không tồn tại vẫn đem so với chuỗi này cho tốn thời gian như nhau, để không ai đo
     *  thời gian mà biết được số nào có tài khoản. */
    private static final String DUMMY_HASH = EncryptService.encode(UUID.randomUUID().toString());

    private final AccountRepository _accountRepository;
    private final ShopAccountRepository _shopAccountRepository;
    private final JWTService _jwtService;
    private final CacheService _cacheService;
    private final AttemptLimiter _attemptLimiter;
    private final ActionHistoryService _actionHistoryService;

    @Value("${cookie.secure}")
    private boolean _cookieSecure;

    @Value("${cookie.same-site}")
    private String _cookieSameSite;

    /**
     * Đăng nhập bằng số điện thoại và mật khẩu.
     *
     * @param ipAddress địa chỉ máy đang gõ, dùng để đếm số lần sai
     * @throws ResponseStatusException 401 sai số hoặc sai mật khẩu (cùng một câu báo); 429 gõ sai quá nhiều lần
     */
    public AuthLoginResponse login(AuthLoginRequest request, String ipAddress, HttpServletResponse response) {
        String phone = request.getPhone().trim();

        // Đếm theo ba ô: cặp SĐT + máy (5 lần), riêng SĐT và riêng máy (cao hơn, chặn kiểu dò rải).
        // Không khoá chỉ theo SĐT ở mức 5 lần, vì kẻ xấu cố tình gõ sai là chủ quán cũng bị khoá ngoài
        Counter pair = AuthServiceExtension.loginCounter(phone + "|" + ipAddress, 5);
        Counter byPhone = AuthServiceExtension.loginCounter(phone, 50);
        Counter byIp = AuthServiceExtension.loginCounter(ipAddress, 100);
        _attemptLimiter.begin(pair, byPhone, byIp);

        Account account = _accountRepository.findByPhone(phone).orElse(null);
        boolean isMatched = EncryptService.matches(request.getPassword(),
                account == null ? DUMMY_HASH : account.getPwHashed());
        if (account == null || !isMatched) {
            if (_attemptLimiter.failed(pair, byPhone, byIp) && account != null) {
                _actionHistoryService.create(account.getId(), null, ETypeReference.ACCOUNT, account.getId(),
                        ActionMessage.ACCOUNT_LOGIN_BLOCKED, "Tài khoản: " + account.getName() + "\nMáy: " + ipAddress);
            }
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_ACCOUNT_NOT_FOUND);
        }
        _attemptLimiter.clear(pair, byPhone, AuthServiceExtension.pinCounter(account.getId()));
        _attemptLimiter.refund(byIp);

        if (!Boolean.TRUE.equals(account.getIsActive())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_DISABLE);
        }

        return AuthServiceExtension.issueTokens(_jwtService, _cacheService, _cookieSecure, _cookieSameSite, account,
                Instant.now(), response);
    }

    /**
     * Xin vé mới bằng thẻ dài ngày trong cookie. Giao diện tự gọi khi vé 15 phút hết hạn.
     *
     * Mỗi thẻ dùng đúng một lần rồi đổi thẻ mới, nên ai chép trộm được thẻ cũ cũng không dùng được.
     */
    public AuthLoginResponse refresh(String refreshToken, HttpServletResponse response) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_REFRESH_TOKEN_INVALID);
        }

        UUID accountId = _cacheService.getAndDelete(CacheKey.AUTH_REFRESH_TOKEN + ":" + refreshToken, UUID.class);
        Account account = accountId == null ? null : _accountRepository.findById(accountId).orElse(null);
        if (account == null || !Boolean.TRUE.equals(account.getIsActive())) {
            AuthServiceExtension.clearCookie(_cookieSecure, _cookieSameSite, CacheKey.AUTH_REFRESH_TOKEN, response);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    account == null ? ErrorMessage.AUTH_REFRESH_TOKEN_INVALID : ErrorMessage.AUTH_DISABLE);
        }

        return AuthServiceExtension.issueTokens(_jwtService, _cacheService, _cookieSecure, _cookieSameSite, account,
                AuthServiceExtension.getLoginAt(refreshToken), response);
    }

    public boolean logout(String refreshToken, String accessToken, HttpServletResponse response) {
        revokeDevice(refreshToken, accessToken);
        AuthServiceExtension.clearCookie(_cookieSecure, _cookieSameSite, CacheKey.AUTH_REFRESH_TOKEN, response);
        return true;
    }

    /** Danh sách người cùng cửa hàng có thể đổi sang bằng PIN, để hiện thành các nút bấm tên. */
    public List<AuthSwitchableResponse> getSwitchable(UserHeader user) {
        return _shopAccountRepository.findSwitchable(AuthServiceExtension.parseId(user)).stream()
                .map(account -> AuthSwitchableResponse.builder()
                        .id(account.getId())
                        .name(account.getName())
                        .build())
                .toList();
    }

    /**
     * ĐỔI NGƯỜI trên máy chung của quán: bấm tên mình, gõ PIN, khoảng 2 giây, không phải đăng xuất.
     *
     * Từ lúc này đơn hàng ghi tên người mới. Quyền cũng theo người mới: nhân viên đổi vào thì không thấy doanh thu.
     *
     * Sai PIN, người đó đã bị khoá, hay không cùng cửa hàng đều báo CÙNG một câu "Mã PIN không đúng",
     * để người dò không biết mình sai ở đâu.
     */
    public AuthLoginResponse switchAccount(UserHeader user, AuthSwitchRequest request, String refreshToken,
            String accessToken, String ipAddress, HttpServletResponse response) {
        // Máy phải đang giữ thẻ dài ngày thật của người cũ. Không kiểm thì ai lấy được một vé 15 phút là đổi được
        // thành thẻ 15 ngày, hoặc tự sửa ngày đăng nhập trong thẻ để không bao giờ phải gõ lại mật khẩu
        UUID tokenOwner = refreshToken == null || refreshToken.isBlank()
                ? null
                : _cacheService.get(CacheKey.AUTH_REFRESH_TOKEN + ":" + refreshToken, UUID.class);
        if (!AuthServiceExtension.parseId(user).equals(tokenOwner)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_REFRESH_TOKEN_INVALID);
        }

        // Đếm theo NGƯỜI BỊ DÒ, không theo máy: đổi máy khác hay xoá cookie cũng không được đếm lại từ đầu
        Counter counter = AuthServiceExtension.pinCounter(request.getAccountId());
        _attemptLimiter.begin(counter);

        Account target = _shopAccountRepository.findSwitchable(AuthServiceExtension.parseId(user)).stream()
                .filter(account -> account.getId().equals(request.getAccountId()))
                .findFirst()
                .orElse(null);
        boolean isMatched = EncryptService.matches(request.getPin(),
                target == null ? DUMMY_HASH : target.getPinHashed());
        if (target == null || !isMatched) {
            if (_attemptLimiter.failed(counter) && target != null) {
                _actionHistoryService.create(user, null, ETypeReference.ACCOUNT, target.getId(),
                        ActionMessage.ACCOUNT_PIN_BLOCKED, "Tài khoản bị dò: " + target.getName() + "\nMáy: "
                                + ipAddress);
            }
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorMessage.AUTH_PIN_INVALID);
        }
        _attemptLimiter.clear(counter);

        // Thu vé của người cũ trên máy này rồi phát vé cho người mới. Thẻ dài ngày giữ nguyên ngày đăng nhập đầu tiên
        revokeDevice(refreshToken, accessToken);
        return AuthServiceExtension.issueTokens(_jwtService, _cacheService, _cookieSecure, _cookieSameSite, target,
                AuthServiceExtension.getLoginAt(refreshToken), response);
    }

    /**
     * Tự đổi mật khẩu. Mọi máy khác đang đăng nhập tài khoản này bị thoát, riêng máy đang dùng được phát vé mới.
     *
     * @throws ResponseStatusException 400 sai mật khẩu hiện tại hoặc mật khẩu mới dễ đoán; 429 gõ sai quá nhiều lần
     */
    public AuthLoginResponse changePassword(UserHeader user, AuthChangePasswordRequest request,
            HttpServletResponse response) {
        Account account = checkCurrentPassword(user, request.getCurrentPassword());
        if (request.getCurrentPassword().equals(request.getNewPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.AUTH_NEW_PASSWORD_SAME);
        }
        SecretRules.checkPassword(request.getNewPassword(), account.getPhone());

        account.setPwHashed(EncryptService.encode(request.getNewPassword()));
        _accountRepository.save(account);
        _actionHistoryService.create(user, null, ETypeReference.ACCOUNT, account.getId(),
                ActionMessage.ACCOUNT_CHANGE_PASSWORD, "Tài khoản: " + account.getName());

        return renewDevice(account, response);
    }

    /** Tự đổi mã PIN, phải gõ lại mật khẩu. Quản trị viên không có PIN nên không gọi được. */
    public AuthLoginResponse changePin(UserHeader user, AuthChangePinRequest request, HttpServletResponse response) {
        Account account = checkCurrentPassword(user, request.getCurrentPassword());
        if (Boolean.TRUE.equals(account.getIsAdmin())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.AUTH_PIN_NOT_ALLOWED);
        }
        SecretRules.checkPin(request.getNewPin());

        account.setPinHashed(EncryptService.encode(request.getNewPin()));
        _accountRepository.save(account);
        _attemptLimiter.clear(AuthServiceExtension.pinCounter(account.getId()));
        _actionHistoryService.create(user, null, ETypeReference.ACCOUNT, account.getId(),
                ActionMessage.ACCOUNT_CHANGE_PIN, "Tài khoản: " + account.getName());

        return renewDevice(account, response);
    }

    /** Đuổi mọi máy đang đăng nhập tài khoản này. Dùng khi khoá tài khoản, đặt lại mật khẩu hoặc PIN. */
    public void revokeTokens(UUID accountId) {
        AuthServiceExtension.runAfterCommit(() -> {
            _cacheService.deleteByValue(CacheKey.AUTH_REFRESH_TOKEN + ":", accountId);
            _cacheService.deleteByValue(CacheKey.AUTH_ACCESS_TOKEN + ":", accountId);
        });
    }

    /** Chỉ thu vé 15 phút. Máy kia tự xin vé mới ngay sau đó, trong vé mới có tên mới. */
    public void revokeAccessTokens(UUID accountId) {
        AuthServiceExtension.runAfterCommit(
                () -> _cacheService.deleteByValue(CacheKey.AUTH_ACCESS_TOKEN + ":", accountId));
    }

    /** Quản trị viên vừa đặt lại mật khẩu hoặc PIN cho ai đó: bỏ luôn khoá do gõ sai trước đó. */
    public void clearAttempts(Account account) {
        _attemptLimiter.clear(AuthServiceExtension.pinCounter(account.getId()));
        // Khoá theo cặp có dạng "login:<sđt>|<máy>", nên xoá theo phần đầu là bỏ khoá ở mọi máy
        _attemptLimiter.clearPrefix("login:" + account.getPhone());
    }

    private void revokeDevice(String refreshToken, String accessToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            _cacheService.delete(CacheKey.AUTH_REFRESH_TOKEN + ":" + refreshToken);
        }
        if (accessToken != null && !accessToken.isBlank()) {
            _cacheService.delete(CacheKey.AUTH_ACCESS_TOKEN + ":" + accessToken);
        }
    }

    private AuthLoginResponse renewDevice(Account account, HttpServletResponse response) {
        revokeTokens(account.getId());
        return AuthServiceExtension.issueTokens(_jwtService, _cacheService, _cookieSecure, _cookieSameSite, account,
                Instant.now(), response);
    }

    private Account checkCurrentPassword(UserHeader user, String password) {
        UUID id = AuthServiceExtension.parseId(user);
        // Người mượn được máy đang mở sẵn cũng không được dò mật khẩu ở form đổi mật khẩu
        Counter counter = AuthServiceExtension.loginCounter("confirm|" + id, 5);
        _attemptLimiter.begin(counter);

        Account account = _accountRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.ACCOUNT_NOT_FOUND));
        if (!EncryptService.matches(password, account.getPwHashed())) {
            _attemptLimiter.failed(counter);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.AUTH_CURRENT_PASSWORD_INVALID);
        }
        _attemptLimiter.clear(counter);
        return account;
    }

    /** Các hàm phụ về vé đăng nhập và cookie. */
    public static class AuthServiceExtension {
        private static final Duration LOGIN_WINDOW = Duration.ofMinutes(15);
        private static final Duration PIN_WINDOW = Duration.ofHours(24);
        private static final int MAX_PIN_ATTEMPTS = 5;
        /** Đứng giữa mã ngẫu nhiên và ngày đăng nhập trong thẻ dài ngày. */
        private static final String TOKEN_SEPARATOR = "_";

        private AuthServiceExtension() {
        }

        /**
         * Chờ database lưu xong rồi mới thu vé. Không ở trong gói lệnh nào thì làm luôn.
         *
         * Lý do: thu vé trước khi lưu xong thì có một khoảnh khắc database vẫn ghi "chưa khoá", máy kia kịp xin vé mới
         * và vẫn dùng tiếp được dù tài khoản đã bị khoá.
         */
        public static void runAfterCommit(Runnable action) {
            if (!TransactionSynchronizationManager.isSynchronizationActive()) {
                action.run();
                return;
            }
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        }

        public static Counter loginCounter(String key, int max) {
            return new Counter("login:" + key, max, LOGIN_WINDOW);
        }

        public static Counter pinCounter(UUID accountId) {
            return new Counter("pin:" + accountId, MAX_PIN_ATTEMPTS, PIN_WINDOW);
        }

        /** Lấy id người đang đăng nhập. @throws ResponseStatusException 401 khi chưa đăng nhập */
        public static UUID parseId(UserHeader user) {
            try {
                return UUID.fromString(user.getId());
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_UNAUTHORIZED);
            }
        }

        /** Phát cả hai loại vé cho một máy. */
        public static AuthLoginResponse issueTokens(JWTService jwtService, CacheService cacheService,
                boolean cookieSecure, String cookieSameSite, Account account, Instant loginAt,
                HttpServletResponse response) {
            // Hạn còn lại tính từ lần gõ mật khẩu: tối đa 30 ngày, dù ngày nào cũng dùng
            Duration remaining = Duration.between(Instant.now(), loginAt.plus(Expiration.AUTH_SESSION_MAX));
            if (!remaining.isPositive()) {
                clearCookie(cookieSecure, cookieSameSite, CacheKey.AUTH_REFRESH_TOKEN, response);
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_REFRESH_TOKEN_INVALID);
            }
            Duration expiration = remaining.compareTo(Expiration.AUTH_REFRESH_TOKEN) < 0
                    ? remaining
                    : Expiration.AUTH_REFRESH_TOKEN;

            String accessToken = jwtService.generateAccessToken(account);
            cacheService.set(CacheKey.AUTH_ACCESS_TOKEN + ":" + accessToken, account.getId(),
                    Expiration.AUTH_ACCESS_TOKEN);

            // Ngày đăng nhập nằm ngay trong thẻ. Sửa số đó đi thì thẻ thành chuỗi khác, tra ở Redis không thấy là hỏng
            String refreshToken = UUID.randomUUID() + TOKEN_SEPARATOR + loginAt.getEpochSecond();
            cacheService.set(CacheKey.AUTH_REFRESH_TOKEN + ":" + refreshToken, account.getId(), expiration);
            response.addHeader(HttpHeaders.SET_COOKIE, toCookie(cookieSecure, cookieSameSite,
                    CacheKey.AUTH_REFRESH_TOKEN, refreshToken, expiration).toString());

            return AuthLoginResponse.builder().accessToken(accessToken).build();
        }

        public static Instant getLoginAt(String refreshToken) {
            try {
                return Instant.ofEpochSecond(
                        Long.parseLong(refreshToken.substring(refreshToken.lastIndexOf(TOKEN_SEPARATOR) + 1)));
            } catch (RuntimeException e) {
                // Thẻ phát từ bản cũ chưa có ngày đăng nhập: tính là vừa đăng nhập
                return Instant.now();
            }
        }

        public static void clearCookie(boolean cookieSecure, String cookieSameSite, String name,
                HttpServletResponse response) {
            response.addHeader(HttpHeaders.SET_COOKIE,
                    toCookie(cookieSecure, cookieSameSite, name, "", Duration.ZERO).toString());
        }

        /**
         * httpOnly: JavaScript không đọc được cookie, nên trang có bị chèn mã độc cũng không lấy được thẻ.
         * path "/auth": trình duyệt chỉ gửi thẻ tới các địa chỉ đăng nhập, không gửi kèm mọi yêu cầu.
         * sameSite: trang web lạ gọi tới thì trình duyệt không gửi kèm cookie.
         */
        private static ResponseCookie toCookie(boolean cookieSecure, String cookieSameSite, String name, String value,
                Duration maxAge) {
            return ResponseCookie.from(name, value)
                    .httpOnly(true)
                    .secure(cookieSecure)
                    .path("/auth")
                    .maxAge(maxAge)
                    .sameSite(cookieSameSite)
                    .build();
        }
    }
}

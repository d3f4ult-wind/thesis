package com.thesis.backend.service.auth;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.util.WebUtils;

import com.thesis.backend.config.AppProperties;
import com.thesis.backend.dto.auth.request.LoginRequest;
import com.thesis.backend.dto.auth.request.SwitchRequest;
import com.thesis.backend.dto.auth.response.LoginResponse;
import com.thesis.backend.dto.auth.response.MeResponse;
import com.thesis.backend.dto.auth.response.SwitchResponse;
import com.thesis.backend.dto.auth.response.SwitchableUser;
import com.thesis.backend.entity.account.Account;
import com.thesis.backend.entity.account.Role;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.service.cache.CacheService;
import com.thesis.backend.shared.constant.CacheKey;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.constant.Expiration;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.encrypt.Encrypt;
import com.thesis.backend.shared.exception.ApiException;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * ĐĂNG NHẬP / PHIÊN ĐĂNG NHẬP / ĐỔI NGƯỜI BẰNG PIN.
 *
 * Bộ khung có sẵn hàm login (JWT + refresh token trong cache). Khi refactor thêm (REFACTOR.md R08, R11):
 *   - refresh: lấy access token mới bằng cookie refresh_token (trượt hạn 7 ngày, không xoay vòng token).
 *   - logout : xoá refresh token khỏi cache + xoá cookie.
 *   - switchableUsers / switchAccount: đổi người trên máy chung bằng PIN – thay cho UserSwitchService
 *     của dự án gốc, QUY TẮC GIỮ NGUYÊN (design/NGHIEP_VU.md mục 6.2):
 *       + chỉ đổi sang tài khoản đang hoạt động, không phải ADMIN, đã có PIN;
 *       + sai PIN 5 lần liên tiếp (app.pin.max-attempts) -> khoá đổi người 5 phút (app.pin.block-minutes)
 *         THEO PHIÊN TRÌNH DUYỆT -> 429 PIN_BLOCKED; đúng một lần -> đếm lại từ 0;
 *       + mọi kiểu sai (không có người đó, người đó bị khoá, sai PIN) đều trả CÙNG lỗi 403 PIN_INVALID
 *         để kẻ gian không dò được ai tồn tại.
 *
 * "PHIÊN TRÌNH DUYỆT" LÀ GÌ KHI KHÔNG CÒN SESSION?
 *   Mỗi lần đăng nhập, server tạo một refresh token ngẫu nhiên (UUID), lưu trong cache và gửi về trình duyệt
 *   bằng cookie HttpOnly. Cookie này ở nguyên trên trình duyệt đó cho tới khi đăng xuất / hết hạn – kể cả
 *   khi đổi người. Vì vậy refresh token đóng vai trò "mã phiên" của bản gốc:
 *     - cache "refresh_token:<token>"      -> RefreshSession(người đang dùng máy, có ghi nhớ không)
 *     - cache "pin_switch_failed:<token>"  -> số lần sai PIN liên tiếp trên trình duyệt đó
 *     - cache "pin_switch_blocked:<token>" -> đang bị khoá đổi người (tự hết sau 5 phút nhờ TTL của cache)
 *   Đổi người = ghi lại "refresh_token:<token>" trỏ sang người mới + cấp access token mới.
 *
 * Lưu ý: cache nằm trong bộ nhớ (Caffeine) – khởi động lại server là mọi người phải đăng nhập lại (R08).
 */
// @Service: lớp nghiệp vụ do Spring quản lý. @RequiredArgsConstructor: Lombok sinh constructor cho các trường final.
@Service
@RequiredArgsConstructor
public class AuthService {

    /**
     * Đường dẫn gắn với cookie refresh_token: trình duyệt CHỈ gửi cookie này khi gọi /api/auth/**
     * (refresh, logout, switch) – các API nghiệp vụ không mang theo, giảm nguy cơ lộ.
     * (Bộ khung ghi "/auth" – không khớp đường dẫn thật /api/auth nên đã sửa, xem REFACTOR.md mục 3.)
     */
    private static final String REFRESH_COOKIE_PATH = "/api/auth";

    private final AccountRepository _accountRepository;
    private final JWTService _jwtService;
    private final CacheService _cacheService;
    private final AppProperties _props;

    /** true khi chạy HTTPS (production) -> cookie chỉ gửi qua HTTPS. Đọc từ jwt.cookie-secure (mặc định false). */
    // @Value("${khoá:mặc định}"): đọc một giá trị trong application.properties; không có khoá thì dùng mặc định.
    @Value("${jwt.cookie-secure:false}")
    private boolean _cookieSecure;

    /**
     * Thông tin lưu trong cache cho mỗi refresh token (mỗi "phiên trình duyệt").
     * Ví dụ: refresh_token:3f2a...  ->  {"accountId":"00000000-0000-0000-0000-000000000002","rememberMe":true}
     *
     * @param accountId  người ĐANG dùng máy trên phiên này (đổi khi đổi người bằng PIN)
     * @param rememberMe có tích "Ghi nhớ đăng nhập" không (quyết định cookie có hạn hay cookie phiên)
     */
    // record lồng trong class: Java tự hiểu là "static", dùng được độc lập (CacheService đổi qua lại JSON).
    public record RefreshSession(UUID accountId, boolean rememberMe) {
    }

    // =====================================================================
    // ĐĂNG NHẬP – ĐĂNG XUẤT – LÀM MỚI TOKEN
    // =====================================================================

    /**
     * Đăng nhập bằng số điện thoại + mật khẩu (bộ khung; thêm "ghi nhớ đăng nhập" và mã lỗi).
     *
     * Ví dụ: login({phone 0900000002, password me123, rememberMe true})
     *   -> trả {"access_token":"eyJ..."} + header Set-Cookie: refresh_token=...; HttpOnly; Path=/api/auth; Max-Age=604800
     *
     * @param request  SĐT, mật khẩu, có ghi nhớ không
     * @param response để gắn cookie refresh_token
     * @return access token (sống 15 phút – Expiration.JWT_ACCESS_TOKEN_MS)
     * @throws ApiException 401 BAD_CREDENTIALS nếu sai SĐT / mật khẩu (cùng một câu báo, không lộ SĐT nào tồn tại);
     *                      401 ACCOUNT_DISABLED nếu tài khoản đã bị khoá
     */
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request, HttpServletResponse response) {
        // Bước 1: tìm tài khoản theo SĐT. Optional.orElseThrow: không có thì ném lỗi.
        Account account = _accountRepository.findByPhone(request.getPhone())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS",
                        ErrorMessage.AUTH_ACCOUNT_NOT_FOUND));

        // Bước 2: so mật khẩu với bản băm (BCrypt). Sai -> cùng câu báo như không có SĐT.
        String pwHashed = account.getPwHashed();
        if (pwHashed != null && !pwHashed.isEmpty() && !Encrypt.matches(request.getPassword(), pwHashed)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS", ErrorMessage.AUTH_ACCOUNT_NOT_FOUND);
        }

        // Bước 3: tài khoản bị khoá / chưa có mật khẩu / vai trò lạ -> không cho vào.
        if (pwHashed == null || pwHashed.isEmpty() || !account.active() || account.role() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "ACCOUNT_DISABLED", ErrorMessage.AUTH_DISABLE);
        }

        // Bước 4: cấp refresh token (cookie) – Boolean.TRUE.equals(x): an toàn khi x là null.
        issueRefreshToken(account.getId(), Boolean.TRUE.equals(request.getRememberMe()), response);

        // Bước 5: cấp access token. LoginResponse.builder() do @Builder (Lombok) sinh.
        return LoginResponse.builder().accessToken(_jwtService.generateAccessToken(account)).build();
    }

    /**
     * Lấy access token mới khi token cũ hết hạn (15 phút) – frontend tự gọi khi gặp 401 (js/api.js).
     * "Trượt hạn": mỗi lần refresh, refresh token được gia hạn thêm 7 ngày kể từ lúc đó (không đổi giá trị).
     *
     * @param request  để đọc cookie refresh_token
     * @param response để gia hạn cookie
     * @return access token mới của người ĐANG dùng máy trên phiên này
     * @throws ApiException 401 REFRESH_INVALID nếu không có / hết hạn cookie;
     *                      401 ACCOUNT_DISABLED nếu tài khoản vừa bị khoá (phiên bị huỷ luôn)
     */
    @Transactional(readOnly = true)
    public LoginResponse refresh(HttpServletRequest request, HttpServletResponse response) {
        // Bước 1: đọc cookie và tra cache.
        String token = readRefreshCookie(request);
        RefreshSession session = token == null ? null : _cacheService.get(refreshKey(token));
        if (session == null) {
            clearRefreshCookie(response);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "REFRESH_INVALID", ErrorMessage.AUTH_REFRESH_INVALID);
        }

        // Bước 2: đọc lại tài khoản từ CSDL – bị khoá / bị xoá thì huỷ phiên (thay SessionUserRefreshFilter – R10).
        Account account = _accountRepository.findById(session.accountId()).orElse(null);
        if (account == null || !account.active() || account.role() == null) {
            _cacheService.delete(refreshKey(token));
            clearRefreshCookie(response);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "ACCOUNT_DISABLED", ErrorMessage.AUTH_ACCOUNT_DISABLED_NOW);
        }

        // Bước 3: gia hạn phiên (ghi lại cùng token với hạn mới) rồi cấp access token mới.
        storeRefreshSession(token, session, response);
        return LoginResponse.builder().accessToken(_jwtService.generateAccessToken(account)).build();
    }

    /**
     * Đăng xuất: xoá refresh token khỏi cache + xoá cookie. Access token cũ (nếu còn) tự hết hạn sau ≤ 15 phút;
     * frontend xoá nó khỏi sessionStorage ngay.
     * Gọi nhiều lần / khi chưa đăng nhập cũng không lỗi.
     */
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        String token = readRefreshCookie(request);
        if (token != null) {
            _cacheService.delete(refreshKey(token));
        }
        clearRefreshCookie(response);
    }

    // =====================================================================
    // ĐỔI NGƯỜI BẰNG PIN (D15)
    // =====================================================================

    /**
     * Danh sách người có thể đổi sang: đang hoạt động, không phải ADMIN, đã đặt PIN.
     *
     * @return ví dụ [Bố, Mẹ, Con gái, Nhân viên A]
     */
    @Transactional(readOnly = true)
    public List<SwitchableUser> switchableUsers() {
        return _accountRepository
                .findByIsActiveTrueAndRoleCodeNotAndPinHashedIsNotNullOrderByCreatedAtAscPhoneAsc(Role.ADMIN.code())
                .stream().map(SwitchableUser::from).toList();
    }

    /**
     * Đổi người đang dùng máy sang người khác bằng PIN của người đó.
     *
     * Ví dụ: Bố đang đăng nhập, Mẹ chọn tên mình, gõ PIN 2222 -> trả access token của Mẹ;
     *        từ giờ đơn hàng tạo trên máy này ghi người bán là Mẹ.
     *
     * @param req      người muốn đổi sang + PIN
     * @param me       người đang đăng nhập (dùng làm "mã phiên" dự phòng khi trình duyệt không gửi cookie)
     * @param request  để đọc cookie refresh_token (mã phiên trình duyệt)
     * @param response để gia hạn / cấp cookie
     * @return access token mới + thông tin người mới
     * @throws ApiException 429 PIN_BLOCKED nếu đang bị khoá đổi người; 403 PIN_INVALID nếu sai (mọi nguyên nhân)
     */
    @Transactional(readOnly = true)
    public SwitchResponse switchAccount(SwitchRequest req, UserHeader me,
                                        HttpServletRequest request, HttpServletResponse response) {
        // Bước 1: xác định "phiên trình duyệt" (xem Javadoc của lớp).
        String refreshToken = readRefreshCookie(request);
        String sessionKey = refreshToken != null ? refreshToken : me.getId();

        // Bước 2: đang bị khoá đổi người? (khoá cache tự biến mất sau block-minutes phút)
        if (_cacheService.get(CacheKey.PIN_SWITCH_BLOCKED + ":" + sessionKey) != null) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "PIN_BLOCKED", ErrorMessage.PIN_BLOCKED);
        }

        // Bước 3: tìm người được chọn – phải đang hoạt động, không phải ADMIN, có PIN.
        // filter(...) trên Optional: không thoả điều kiện thì Optional thành rỗng -> orElse(null).
        Account target = _accountRepository.findById(req.userId())
                .filter(Account::active)
                .filter(a -> a.role() != null && a.role() != Role.ADMIN && a.getPinHashed() != null)
                .orElse(null);

        // Bước 4: không hợp lệ hoặc sai PIN -> tăng bộ đếm, báo CÙNG một lỗi.
        if (target == null || !Encrypt.matches(req.pin(), target.getPinHashed())) {
            registerFailure(sessionKey);
            throw new ApiException(HttpStatus.FORBIDDEN, "PIN_INVALID", ErrorMessage.PIN_INVALID);
        }

        // Bước 5: đúng -> đếm lại từ 0.
        _cacheService.delete(CacheKey.PIN_SWITCH_FAILED + ":" + sessionKey);

        // Bước 6: gắn phiên trình duyệt sang người mới (refresh sau này sẽ ra token của người mới).
        RefreshSession current = refreshToken == null ? null : _cacheService.get(refreshKey(refreshToken));
        if (current != null) {
            storeRefreshSession(refreshToken, new RefreshSession(target.getId(), current.rememberMe()), response);
        } else {
            // Hiếm: cookie đã hết hạn -> mở phiên mới cho người vừa đổi sang (cookie phiên, không ghi nhớ).
            issueRefreshToken(target.getId(), false, response);
        }

        // Bước 7: access token của người mới + thông tin để giao diện hiện "Đã đổi sang <tên>".
        return new SwitchResponse(_jwtService.generateAccessToken(target), MeResponse.from(UserHeader.from(target)));
    }

    // =====================================================================
    // HÀM PHỤ
    // =====================================================================

    /**
     * Ghi nhận một lần sai PIN. Đủ max-attempts lần liên tiếp -> đặt khoá đổi người block-minutes phút
     * và xoá bộ đếm (hết khoá thì đếm lại từ 0 – giống bản gốc).
     */
    private void registerFailure(String sessionKey) {
        String failedKey = CacheKey.PIN_SWITCH_FAILED + ":" + sessionKey;
        // CacheService.get trả về kiểu mình gán vào (ở đây Integer); chưa có thì null.
        Integer previous = _cacheService.get(failedKey);
        int failed = (previous == null ? 0 : previous) + 1;
        if (failed >= _props.pin().maxAttempts()) {
            _cacheService.set(CacheKey.PIN_SWITCH_BLOCKED + ":" + sessionKey, Boolean.TRUE,
                    Duration.ofMinutes(_props.pin().blockMinutes()));
            _cacheService.delete(failedKey);
        } else {
            // Bộ đếm sống bằng một phiên đăng nhập (bản gốc lưu trong session).
            _cacheService.set(failedKey, failed, Duration.ofMillis(Expiration.JWT_REFRESH_TOKEN_MS));
        }
    }

    /** Tạo refresh token mới cho một người (đăng nhập, hoặc đổi người khi không còn cookie). */
    private void issueRefreshToken(UUID accountId, boolean rememberMe, HttpServletResponse response) {
        // UUID ngẫu nhiên 122 bit – không đoán được.
        String token = UUID.randomUUID().toString();
        storeRefreshSession(token, new RefreshSession(accountId, rememberMe), response);
    }

    /**
     * Lưu (hoặc gia hạn) phiên vào cache 7 ngày và gửi cookie về trình duyệt.
     * Có ghi nhớ -> cookie có Max-Age 7 ngày; không -> cookie phiên (không Max-Age, đóng trình duyệt là mất).
     */
    private void storeRefreshSession(String token, RefreshSession session, HttpServletResponse response) {
        Duration ttl = Duration.ofMillis(Expiration.JWT_REFRESH_TOKEN_MS);
        _cacheService.set(refreshKey(token), session, ttl);

        // ResponseCookie.from(tên, giá trị)...build(): dựng chuỗi header Set-Cookie (cách bộ khung đang dùng).
        ResponseCookie.ResponseCookieBuilder cookie = ResponseCookie.from(CacheKey.JWT_REFRESH_TOKEN, token)
                .httpOnly(true)              // JavaScript (XSS) không đọc được cookie này
                .secure(_cookieSecure)       // true khi chạy HTTPS ở production
                .path(REFRESH_COOKIE_PATH)   // chỉ gửi kèm khi gọi /api/auth/**
                .sameSite("Lax");            // chống CSRF cơ bản: trang web khác không gửi kèm cookie khi POST
        if (session.rememberMe()) {
            cookie.maxAge(ttl);
        }
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.build().toString());
    }

    /** Xoá cookie refresh_token trên trình duyệt (gửi cookie cùng tên, cùng path, Max-Age=0). */
    private void clearRefreshCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(CacheKey.JWT_REFRESH_TOKEN, "")
                .httpOnly(true)
                .secure(_cookieSecure)
                .path(REFRESH_COOKIE_PATH)
                .sameSite("Lax")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    /** Đọc giá trị cookie refresh_token; không có / rỗng -> null. WebUtils.getCookie là hàm tiện ích của Spring. */
    private static String readRefreshCookie(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, CacheKey.JWT_REFRESH_TOKEN);
        return cookie != null && StringUtils.hasText(cookie.getValue()) ? cookie.getValue() : null;
    }

    /** Khoá cache của một refresh token, ví dụ "refresh_token:3f2a..." (cách đặt khoá của bộ khung). */
    private static String refreshKey(String token) {
        return CacheKey.JWT_REFRESH_TOKEN + ":" + token;
    }
}

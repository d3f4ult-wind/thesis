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
import com.thesis.backend.entity.activity.ActivityAction;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.service.activity.ActivityLogService;
import com.thesis.backend.service.cache.CacheService;
import com.thesis.backend.shared.constant.CacheKey;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.constant.Expiration;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.encrypt.Encrypt;
import com.thesis.backend.shared.exception.ApiException;
import com.thesis.backend.shared.util.ClientIp;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * ĐĂNG NHẬP / PHIÊN ĐĂNG NHẬP / ĐỔI NGƯỜI BẰNG PIN.
 *
 * Bộ khung có sẵn hàm login (JWT + refresh token trong cache). Khi refactor thêm (REFACTOR.md R08, R11):
 *   - refresh: lấy access token mới bằng cookie refresh_token (mỗi lần dùng được gia hạn 7 ngày).
 *   - logout : xoá refresh token khỏi cache + xoá cookie.
 *   - switchableUsers / switchAccount: đổi người trên máy chung bằng PIN (design/NGHIEP_VU.md mục 6.2):
 *       + chỉ đổi sang tài khoản đang hoạt động, không phải ADMIN, đã có PIN;
 *       + mọi kiểu sai (không có người đó, người đó bị khoá, sai PIN) đều trả CÙNG lỗi 403 PIN_INVALID
 *         để kẻ gian không dò được ai tồn tại.
 *
 * SỬA 25/12/2026 (design/NHAT_KY_SUA_LOI.md, lỗi số 3 và phần 2):
 *   - PIN: đếm số lần sai theo TÀI KHOẢN BỊ THỬ, không đếm theo cookie như trước. Cookie do trình duyệt gửi lên nên người dò
 *     tự đổi được, mỗi lần đổi là được đếm lại từ 0. Id của người bị thử thì không đổi được.
 *   - Mật khẩu: sai 5 lần thì khoá, đếm theo SĐT + địa chỉ máy (AttemptLimiter).
 *   - Đổi mật khẩu / PIN: mọi máy khác bị đăng xuất, nhờ số phiên bản đăng nhập (Account.sessionVersion).
 *   - Một lần đăng nhập dùng được tối đa 30 ngày dù ngày nào cũng mở, sau đó phải gõ lại mật khẩu.
 *
 * "PHIÊN TRÌNH DUYỆT" LÀ GÌ KHI KHÔNG CÒN SESSION?
 *   Mỗi lần đăng nhập, server tạo một refresh token ngẫu nhiên (UUID), lưu trong cache và gửi về trình duyệt
 *   bằng cookie HttpOnly. Cookie này ở nguyên trên trình duyệt đó cho tới khi đăng xuất / hết hạn – kể cả
 *   khi đổi người. Trong cache: "refresh_token:<token>" -> RefreshSession (ai đang dùng máy, đăng nhập từ bao giờ…).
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

    /** Một lần đăng nhập dùng tối đa bao lâu, kể cả khi ngày nào cũng mở app (25/12/2026). */
    private static final Duration MAX_SESSION_AGE = Duration.ofDays(30);

    /**
     * Chuỗi băm của một mật khẩu ngẫu nhiên không ai biết, cùng độ khó (12) với mật khẩu thật. Dùng khi SĐT không tồn tại:
     * vẫn so mật khẩu với chuỗi này cho TỐN THỜI GIAN như thật. Nếu trả lỗi ngay thì người dò chỉ cần bấm giờ là biết
     * SĐT nào có tài khoản (có: khoảng 0,3 giây; không có: vài mili giây).
     */
    private static final String DUMMY_HASH = Encrypt.encode(UUID.randomUUID().toString());

    private final AccountRepository _accountRepository;
    private final JWTService _jwtService;
    private final CacheService _cacheService;
    private final AppProperties _props;
    private final AttemptLimiter _limiter;
    private final ActivityLogService _activityLog;

    /** true khi chạy HTTPS (production) -> cookie chỉ gửi qua HTTPS. Đọc từ jwt.cookie-secure (mặc định false). */
    // @Value("${khoá:mặc định}"): đọc một giá trị trong application.properties; không có khoá thì dùng mặc định.
    @Value("${jwt.cookie-secure:false}")
    private boolean _cookieSecure;

    /**
     * Thông tin lưu trong cache cho mỗi refresh token (mỗi "phiên trình duyệt").
     * Ví dụ: refresh_token:3f2a...  ->  {"accountId":"...0002","rememberMe":true,"version":3,"loginAt":1798167600000}
     *
     * @param accountId  người ĐANG dùng máy trên phiên này (đổi khi đổi người bằng PIN)
     * @param rememberMe có tích "Ghi nhớ đăng nhập" không (quyết định cookie có hạn hay cookie phiên)
     * @param version    số phiên bản đăng nhập của tài khoản lúc mở phiên; tài khoản đổi mật khẩu thì phiên này hết dùng được
     * @param loginAt    thời điểm gõ mật khẩu (mili giây), để buộc đăng nhập lại sau 30 ngày
     */
    // record lồng trong class: Java tự hiểu là "static", dùng được độc lập (CacheService đổi qua lại JSON).
    public record RefreshSession(UUID accountId, boolean rememberMe, int version, long loginAt) {
    }

    // =====================================================================
    // CÁC LUẬT GIỚI HẠN SỐ LẦN SAI (25/12/2026) – cách hoạt động: xem AttemptLimiter
    // =====================================================================

    /** Ô đếm số lần sai PIN của một người – đếm theo người BỊ THỬ. */
    private AttemptLimiter.Counter pinCounter(UUID accountId) {
        return new AttemptLimiter.Counter(new AttemptLimiter.Rule("pin", _props.pin().maxAttempts(), Duration.ofHours(24),
                _props.pin().blockMinutes(), "PIN_BLOCKED", ErrorMessage.PIN_BLOCKED), accountId.toString());
    }

    /**
     * Ô đếm số lần sai mật khẩu của cặp SĐT + máy, ví dụ khoá "0900000002|192.168.1.7".
     * Tại sao không đếm theo SĐT thôi? SĐT cửa hàng ai cũng biết: kẻ phá chỉ cần gõ sai 5 lần là chủ không vào được.
     * Đếm kèm địa chỉ máy thì chỉ máy của kẻ đó bị khoá, máy của chủ vẫn vào bình thường.
     */
    private AttemptLimiter.Counter loginCounter(String phone, String ip) {
        return loginCounter("login", _props.login().maxAttempts(), Duration.ofHours(24), phone + "|" + ip);
    }

    /** Ô đếm của một máy, để chặn máy đó thử lần lượt nhiều SĐT khác nhau. */
    private AttemptLimiter.Counter loginIpCounter(String ip) {
        return loginCounter("login_ip", _props.login().maxPerIp(), Duration.ofHours(1), ip);
    }

    /** Ô đếm của một SĐT tính trên MỌI máy, để chặn nhiều máy cùng dò một SĐT. Ngưỡng cao hơn hẳn để chủ không bị khoá oan. */
    private AttemptLimiter.Counter loginPhoneCounter(String phone) {
        return loginCounter("login_phone", _props.login().maxPerPhone(), Duration.ofHours(1), phone);
    }

    private AttemptLimiter.Counter loginCounter(String name, int max, Duration window, String key) {
        return new AttemptLimiter.Counter(new AttemptLimiter.Rule(name, max, window, _props.login().blockMinutes(),
                "LOGIN_BLOCKED", ErrorMessage.AUTH_LOGIN_BLOCKED), key);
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
     * @param request     SĐT, mật khẩu, có ghi nhớ không
     * @param httpRequest để lấy địa chỉ của máy đang đăng nhập (đếm số lần sai)
     * @param response    để gắn cookie refresh_token
     * @return access token (sống 15 phút – Expiration.JWT_ACCESS_TOKEN_MS)
     * @throws ApiException 401 BAD_CREDENTIALS nếu sai SĐT / mật khẩu (cùng một câu báo, không lộ SĐT nào tồn tại);
     *                      401 ACCOUNT_DISABLED nếu mật khẩu đúng nhưng tài khoản đã bị khoá;
     *                      429 LOGIN_BLOCKED nếu sai quá nhiều lần
     */
    // Cố ý KHÔNG đặt @Transactional ở hàm này: so mật khẩu mất khoảng 0,3 giây, nếu mở transaction thì trong 0,3 giây đó
    // giữ luôn một kết nối tới MySQL. Có người gửi dồn dập yêu cầu đăng nhập là hết kết nối, cả nhà không bán được hàng.
    public LoginResponse login(LoginRequest request, HttpServletRequest httpRequest, HttpServletResponse response) {
        // Bước 1 (25/12/2026): xin lượt thử ở cả 3 ô đếm. Ô nào đang bị khoá thì ném lỗi 429 ngay, không so mật khẩu nữa.
        String phone = request.getPhone().trim();
        String ip = ClientIp.of(httpRequest);
        AttemptLimiter.Counter byPair = loginCounter(phone, ip);
        AttemptLimiter.Counter byIp = loginIpCounter(ip);
        AttemptLimiter.Counter byPhone = loginPhoneCounter(phone);
        _limiter.begin(byPair, byIp, byPhone);

        // Bước 2: tìm tài khoản theo SĐT rồi so mật khẩu với bản băm (BCrypt).
        // Không có tài khoản (hoặc chưa có mật khẩu) thì so với chuỗi băm giả cho tốn thời gian như nhau (xem DUMMY_HASH).
        Account account = _accountRepository.findByPhone(phone).orElse(null);
        boolean hasPassword = account != null && StringUtils.hasText(account.getPwHashed());
        boolean matched = Encrypt.matches(request.getPassword(), hasPassword ? account.getPwHashed() : DUMMY_HASH);

        // Bước 3: sai -> ghi nhận, trả CÙNG một câu báo dù sai SĐT hay sai mật khẩu.
        if (!hasPassword || !matched) {
            if (_limiter.failed(byPair, byIp, byPhone)) {
                _activityLog.recordSecurity(ActivityAction.LOGIN_BLOCKED, account == null ? null : account.getId(),
                        account == null ? "SĐT " + phone : account.getDisplayName(), "Sai mật khẩu nhiều lần, SĐT " + phone);
            }
            throw new ApiException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS", ErrorMessage.AUTH_ACCOUNT_NOT_FOUND);
        }

        // Bước 4: đúng mật khẩu = chính chủ -> xoá các ô đếm của SĐT này, kể cả khoá PIN.
        // Ô đếm theo máy chỉ TRẢ LẠI lượt vừa xin, không xoá: nếu xoá thì người dò cứ xen một lần đăng nhập đúng bằng tài khoản
        // của chính mình là được đếm lại từ đầu.
        _limiter.clear(byPair);
        _limiter.clear(byPhone);
        _limiter.clear(pinCounter(account.getId()));
        _limiter.refund(byIp);

        // Bước 5: tài khoản bị khoá / vai trò lạ -> không cho vào.
        if (!account.active() || account.role() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "ACCOUNT_DISABLED", ErrorMessage.AUTH_DISABLE);
        }

        // Bước 6: cấp refresh token (cookie) – Boolean.TRUE.equals(x): an toàn khi x là null.
        issueRefreshToken(account, Boolean.TRUE.equals(request.getRememberMe()), response);

        // Bước 7: cấp access token. LoginResponse.builder() do @Builder (Lombok) sinh.
        return LoginResponse.builder().accessToken(_jwtService.generateAccessToken(account)).build();
    }

    /**
     * Lấy access token mới khi token cũ hết hạn (15 phút) – frontend tự gọi khi gặp 401 (js/api.js).
     * "Trượt hạn": mỗi lần refresh, refresh token được gia hạn thêm 7 ngày kể từ lúc đó (không đổi giá trị), nhưng tổng cộng
     * không quá 30 ngày kể từ lúc gõ mật khẩu.
     *
     * @param request  để đọc cookie refresh_token
     * @param response để gia hạn cookie
     * @return access token mới của người ĐANG dùng máy trên phiên này
     * @throws ApiException 401 REFRESH_INVALID nếu không có / hết hạn cookie, hoặc tài khoản vừa đổi mật khẩu ở máy khác;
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

        // Bước 2b (25/12/2026): phiên mở trước lần đổi mật khẩu gần nhất, hoặc đã quá 30 ngày -> phải đăng nhập lại.
        boolean tooOld = System.currentTimeMillis() - session.loginAt() > MAX_SESSION_AGE.toMillis();
        if (session.version() != account.getSessionVersion() || tooOld) {
            _cacheService.delete(refreshKey(token));
            clearRefreshCookie(response);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "REFRESH_INVALID", ErrorMessage.AUTH_REFRESH_INVALID);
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

    /**
     * (25/12/2026) Sau khi TỰ ĐỔI mật khẩu / PIN: mọi phiên của tài khoản đã bị huỷ (Account.revokeSessions), kể cả máy đang
     * dùng. Hàm này mở lại phiên cho riêng máy đang dùng, để người vừa đổi không bị bắt đăng nhập lại.
     *
     * @param accountId người vừa đổi mật khẩu / PIN
     * @return access token mới; giao diện phải lưu lại thay token cũ
     */
    @Transactional(readOnly = true)
    public LoginResponse renewSession(UUID accountId, HttpServletRequest request, HttpServletResponse response) {
        Account account = _accountRepository.findById(accountId)
                .orElseThrow(() -> ApiException.notFound("Tài khoản", accountId));
        // Bỏ phiên cũ trong cache (nếu có), giữ lại lựa chọn "ghi nhớ đăng nhập" của người dùng.
        String oldToken = readRefreshCookie(request);
        RefreshSession old = oldToken == null ? null : _cacheService.get(refreshKey(oldToken));
        if (oldToken != null) {
            _cacheService.delete(refreshKey(oldToken));
        }
        issueRefreshToken(account, old != null && old.rememberMe(), response);
        return LoginResponse.builder().accessToken(_jwtService.generateAccessToken(account)).build();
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
     * @param request  để đọc cookie refresh_token (phiên của trình duyệt này)
     * @param response để gia hạn / cấp cookie
     * @return access token mới + thông tin người mới
     * @throws ApiException 429 PIN_BLOCKED nếu người đó đang bị khoá đổi bằng PIN; 403 PIN_INVALID nếu sai (mọi nguyên nhân)
     */
    // Không đặt @Transactional – lý do như hàm login.
    public SwitchResponse switchAccount(SwitchRequest req, HttpServletRequest request, HttpServletResponse response) {
        // Bước 1 (sửa 25/12/2026): xin lượt thử, đếm theo id của người BỊ THỬ. Đang bị khoá -> 429, kể cả khi PIN đúng.
        // Người dò đổi cookie, đăng nhập lại, hay xen kẽ PIN đúng của mình thì bộ đếm của người bị thử vẫn không về 0.
        AttemptLimiter.Counter counter = pinCounter(req.userId());
        _limiter.begin(counter);

        // Bước 2: tìm người được chọn – phải đang hoạt động, không phải ADMIN, có PIN.
        // filter(...) trên Optional: không thoả điều kiện thì Optional thành rỗng -> orElse(null).
        Account target = _accountRepository.findById(req.userId())
                .filter(Account::active)
                .filter(a -> a.role() != null && a.role() != Role.ADMIN && a.getPinHashed() != null)
                .orElse(null);

        // Bước 3: so PIN (người không hợp lệ thì so với chuỗi giả cho tốn thời gian như nhau). Sai -> báo CÙNG một lỗi.
        boolean matched = Encrypt.matches(req.pin(), target != null ? target.getPinHashed() : DUMMY_HASH);
        if (target == null || !matched) {
            if (_limiter.failed(counter)) {
                _activityLog.recordSecurity(ActivityAction.PIN_BLOCKED, target == null ? null : target.getId(),
                        target == null ? "(không rõ)" : target.getDisplayName(), "Nhập sai PIN nhiều lần liên tiếp");
            }
            throw new ApiException(HttpStatus.FORBIDDEN, "PIN_INVALID", ErrorMessage.PIN_INVALID);
        }

        // Bước 4: đúng PIN của chính người đó -> đếm lại từ 0.
        _limiter.resetCount(counter);

        // Bước 5: gắn phiên trình duyệt sang người mới (refresh sau này sẽ ra token của người mới).
        String refreshToken = readRefreshCookie(request);
        RefreshSession current = refreshToken == null ? null : _cacheService.get(refreshKey(refreshToken));
        if (current != null) {
            storeRefreshSession(refreshToken, new RefreshSession(target.getId(), current.rememberMe(),
                    target.getSessionVersion(), current.loginAt()), response);
        } else {
            // Hiếm: cookie đã hết hạn hoặc cookie bịa -> mở phiên mới cho người vừa đổi sang (cookie phiên, không ghi nhớ).
            issueRefreshToken(target, false, response);
        }

        // Bước 6: access token của người mới + thông tin để giao diện hiện "Đã đổi sang <tên>".
        return new SwitchResponse(_jwtService.generateAccessToken(target), MeResponse.from(UserHeader.from(target)));
    }

    // =====================================================================
    // HÀM PHỤ
    // =====================================================================

    /** ADMIN vừa đặt lại mật khẩu cho một SĐT -> bỏ khoá đăng nhập của SĐT đó ở mọi máy (AdminAccountController gọi). */
    public void unlockLogin(String phone) {
        _limiter.clearPrefix(loginCounter(phone, ""));   // khoá bắt đầu bằng "<SĐT>|" -> khớp mọi địa chỉ máy
        _limiter.clear(loginPhoneCounter(phone));
    }

    /** ADMIN vừa đặt lại PIN cho một người -> bỏ khoá đổi người bằng PIN của người đó. */
    public void unlockPin(UUID accountId) {
        _limiter.clear(pinCounter(accountId));
    }

    /** Tạo refresh token mới cho một người (đăng nhập, hoặc đổi người khi không còn cookie). */
    private void issueRefreshToken(Account account, boolean rememberMe, HttpServletResponse response) {
        // UUID ngẫu nhiên 122 bit – không đoán được.
        String token = UUID.randomUUID().toString();
        storeRefreshSession(token, new RefreshSession(account.getId(), rememberMe, account.getSessionVersion(),
                System.currentTimeMillis()), response);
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
                .sameSite("Strict");         // yêu cầu xuất phát từ trang web KHÁC thì trình duyệt không gửi kèm cookie này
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
                .sameSite("Strict")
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

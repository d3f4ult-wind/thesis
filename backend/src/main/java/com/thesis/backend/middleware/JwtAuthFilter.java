package com.thesis.backend.middleware;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import com.thesis.backend.entity.account.Account;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.service.auth.JWTService;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * BỘ LỌC XÁC THỰC JWT – chạy TRƯỚC mọi controller, cho từng yêu cầu HTTP (thêm khi refactor – REFACTOR.md R10).
 *
 * Bộ khung có JWTService (tạo / giải mã token) nhưng chưa có bộ lọc đặt "người đang đăng nhập" cho Spring Security,
 * nên anyRequest().authenticated() luôn trả 401. Lớp này lấp chỗ đó và đồng thời thay SessionUserRefreshFilter
 * của bản gốc (design/NGHIEP_VU.md mục 6.3: tài khoản bị khoá phải bị đẩy ra NGAY ở yêu cầu kế tiếp).
 *
 * Các bước với mỗi yêu cầu:
 *   1. Không có header "Authorization: Bearer <token>" -> đi tiếp, coi như CHƯA đăng nhập
 *      (trang tĩnh, /api/auth/login… vẫn vào được; API cần đăng nhập sẽ bị SecurityConfig trả 401).
 *   2. Token sai chữ ký / hết hạn -> như bước 1 (frontend gặp 401 sẽ tự gọi /api/auth/refresh rồi thử lại).
 *   3. Token hợp lệ -> ĐỌC LẠI tài khoản trong CSDL theo id (1 truy vấn theo khoá chính – chấp nhận được).
 *        - Không còn / bị khoá / vai trò lạ -> trả NGAY 401 ACCOUNT_DISABLED (frontend chuyển login.html?disabled).
 *        - (25/12/2026) Số phiên bản trong token khác số trong CSDL (tài khoản vừa đổi mật khẩu) -> coi như CHƯA đăng nhập.
 *        - Còn hoạt động -> đặt UserHeader (dữ liệu MỚI NHẤT: vai trò, tên, người bán) vào SecurityContext.
 *   Nhờ đọc lại CSDL, ADMIN khoá ai / đổi vai trò ai thì có hiệu lực ngay, không phải chờ token hết hạn.
 *
 * KHÔNG đánh dấu @Component: nếu là bean, Spring Boot sẽ tự gắn thêm nó làm bộ lọc chung -> chạy 2 lần.
 * Lớp được tạo bằng "new" trong config/SecurityConfig và chỉ gắn vào chuỗi lọc của Spring Security.
 */
// "extends OncePerRequestFilter": lớp cha của Spring bảo đảm bộ lọc chỉ chạy MỘT lần cho mỗi yêu cầu.
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    /** Các API tự xử lý bằng cookie, không cần (và không nên) xét access token – xem shouldNotFilter. */
    private static final Set<String> SKIP_PATHS = Set.of("/api/auth/login", "/api/auth/refresh", "/api/auth/logout");

    private final JWTService _jwtService;
    private final AccountRepository _accountRepository;
    /** Bộ xử lý lỗi của Spring MVC – chuyển lỗi sang middleware/GlobalExceptionHandler để trả JSON thống nhất. */
    private final HandlerExceptionResolver _resolver;

    /**
     * Bỏ qua đăng nhập / làm mới / đăng xuất: ví dụ máy còn giữ access token của một tài khoản VỪA BỊ KHOÁ
     * thì người khác vẫn đăng nhập được trên máy đó (không bị chặn bởi token cũ).
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return SKIP_PATHS.contains(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // Bước 1: lấy token từ header "Authorization: Bearer eyJ..."
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            chain.doFilter(request, response);   // đi tiếp tới bộ lọc / controller kế tiếp
            return;
        }

        // Bước 2: giải mã + kiểm tra chữ ký, hạn dùng. Lỗi bất kỳ (hết hạn, sửa token…) -> coi như chưa đăng nhập.
        UUID accountId;
        Integer version;
        try {
            Claims claims = _jwtService.extractAllClaims(header.substring(7));   // bỏ 7 ký tự "Bearer "
            accountId = UUID.fromString(claims.get(JWTService.CLAIM_ID, String.class));
            version = claims.get(JWTService.CLAIM_VERSION, Integer.class);
        } catch (Exception e) {
            chain.doFilter(request, response);
            return;
        }

        // Bước 3: đọc lại tài khoản trong CSDL.
        Account account = _accountRepository.findById(accountId).orElse(null);
        if (account == null || !account.active() || account.role() == null) {
            SecurityContextHolder.clearContext();
            // Không gọi chain.doFilter -> yêu cầu dừng ở đây; GlobalExceptionHandler ghi JSON 401 ACCOUNT_DISABLED.
            _resolver.resolveException(request, response, null,
                    new DisabledException(ErrorMessage.AUTH_ACCOUNT_DISABLED_NOW));
            return;
        }

        // Bước 3b (25/12/2026): token cấp TRƯỚC lần đổi mật khẩu gần nhất -> không dùng được nữa.
        // Đi tiếp như chưa đăng nhập: API sẽ trả 401, giao diện thử làm mới phiên, phiên cũ cũng bị từ chối -> về trang đăng nhập.
        if (!account.getSessionVersion().equals(version)) {
            chain.doFilter(request, response);
            return;
        }

        // Bước 4: báo cho Spring Security "người này đã đăng nhập, có quyền ROLE_xxx".
        UserHeader me = UserHeader.from(account);
        UsernamePasswordAuthenticationToken auth = UsernamePasswordAuthenticationToken.authenticated(
                me, null, List.of(new SimpleGrantedAuthority(account.role().authority())));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);

        chain.doFilter(request, response);
    }
}

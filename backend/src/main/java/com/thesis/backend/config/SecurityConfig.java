package com.thesis.backend.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import com.thesis.backend.middleware.JwtAuthFilter;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.service.auth.JWTService;

/**
 * CẤU HÌNH BẢO MẬT (Spring Security) – bộ khung + bảng phân quyền của dự án gốc (D15, quyết định giữ nguyên).
 *
 * Phần của bộ khung (giữ): không CSRF, không form đăng nhập, không HTTP Basic, không session (STATELESS) –
 * mỗi yêu cầu tự mang JWT trong header Authorization.
 * Phần thêm khi refactor:
 *   1. Gắn middleware/JwtAuthFilter để đọc JWT -> đặt người đang đăng nhập (REFACTOR.md R10).
 *   2. Bảng phân quyền THEO ĐƯỜNG DẪN chép từ SecurityConfig bản gốc (thứ tự quan trọng: luật đầu tiên khớp sẽ thắng):
 *        /api/admin/**                          -> chỉ ADMIN
 *        /api/reports/**                        -> chỉ OWNER (doanh thu, lợi nhuận là thông tin của chủ)
 *        /api/activity/orders/**                -> chỉ OWNER (lịch sử thao tác của một đơn – 25/12/2026)
 *        /api/activity                          -> OWNER (mọi việc) hoặc ADMIN (chỉ việc về tài khoản)
 *        POST /api/orders/{id}/cancel           -> chỉ OWNER (huỷ đơn)
 *        POST /api/inventory/adjustments        -> chỉ OWNER (kiểm kê / điều chỉnh tồn)
 *        POST/PUT/DELETE nhóm hàng, NPP, sản phẩm, người bán -> chỉ OWNER
 *        /api/** còn lại                        -> OWNER hoặc STAFF (ADMIN KHÔNG được bán hàng / xem kho)
 *   3. Trang tĩnh (*.html, css, js) mở tự do: trình duyệt không gửi JWT khi mở trang, nên trang tự gọi
 *      /api/auth/me để biết đã đăng nhập chưa (js/layout.js) – trang không chứa dữ liệu nên mở không sao (R17).
 *   3b. (25/12/2026) Header CSP: nói cho trình duyệt biết trang này được phép chạy script và tải dữ liệu từ đâu.
 *   4. Lỗi 401 / 403 do Spring Security phát hiện được chuyển cho GlobalExceptionHandler để trả JSON ProblemDetail
 *      giống mọi lỗi khác: 401 UNAUTHORIZED (frontend sẽ thử refresh), 403 FORBIDDEN.
 */
// @Configuration: lớp khai báo cấu hình (các hàm @Bean tạo đối tượng cho Spring quản lý).
// @EnableWebSecurity: bật Spring Security cho ứng dụng web.
@Configuration
@EnableWebSecurity
public class SecurityConfig {
    // Tên vai trò dùng trong hasRole(...): Spring tự thêm tiền tố "ROLE_" -> ROLE_ADMIN… (khớp Role.authority()).
    private static final String ADMIN = "ADMIN";
    private static final String OWNER = "OWNER";
    private static final String STAFF = "STAFF";

    /**
     * CSP (Content-Security-Policy) – quy định gửi kèm mỗi trang để TRÌNH DUYỆT chặn hộ (25/12/2026).
     *
     * Chống chuyện gì? Giả sử có kẻ đặt tên khách là "<script>...gửi token đi nơi khác...</script>" và một chỗ nào đó trong
     * giao diện quên chuyển ký tự (quên gọi Ui.esc). Không có CSP thì đoạn mã đó chạy. Có CSP thì trình duyệt từ chối chạy,
     * vì script chỉ được lấy từ file .js của chính máy chủ này. Đây là lớp chặn thứ hai, sau Ui.esc.
     *
     * Từng dòng:
     *   default-src 'self'    mặc định mọi thứ chỉ tải từ chính máy chủ này
     *   script-src 'self'     chỉ chạy file .js của mình; không chạy <script> viết thẳng trong trang, không chạy onclick="..."
     *   style-src ... inline  cho phép style="..." viết trong HTML (giao diện đang dùng nhiều; style không chạy được mã)
     *   img-src data: blob:   ảnh nhỏ nhúng trong CSS của Bootstrap (data:) và ảnh sản phẩm tải bằng fetch (blob:)
     *   object-src 'none'     không cho nhúng Flash, PDF…
     *   base-uri, form-action không cho đổi địa chỉ gốc của trang, không cho gửi form ra nơi khác
     *   frame-ancestors none  không cho trang khác nhúng app này vào khung (chống lừa bấm nút)
     */
    private static final String CONTENT_SECURITY_POLICY = String.join("; ",
            "default-src 'self'",
            "script-src 'self'",
            "style-src 'self' 'unsafe-inline'",
            "img-src 'self' data: blob:",
            "object-src 'none'",
            "base-uri 'self'",
            "form-action 'self'",
            "frame-ancestors 'none'");

    /**
     * Chuỗi bộ lọc bảo mật.
     *
     * @param jwtService        giải mã JWT (bộ khung)
     * @param accountRepository đọc lại tài khoản mỗi yêu cầu
     * @param resolver          bộ xử lý lỗi của Spring MVC (bean tên "handlerExceptionResolver") – để lỗi bảo mật
     *                          đi qua middleware/GlobalExceptionHandler. @Qualifier chọn đúng bean theo tên vì
     *                          Spring có nhiều bean cùng kiểu HandlerExceptionResolver.
     */
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JWTService jwtService,
                                            AccountRepository accountRepository,
                                            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver)
            throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable) // Tắt trang /login mặc định
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Header bảo mật. Spring Security tự có sẵn: X-Content-Type-Options, X-Frame-Options, Cache-Control: no-store.
                // Thêm CSP (giải thích ở trên) và Referrer-Policy: bấm link sang trang khác thì không lộ địa chỉ trang đang mở.
                .headers(h -> h
                        .contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY))
                        .referrerPolicy(r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.SAME_ORIGIN)))
                .authorizeHttpRequests(auth -> auth
                        // --- Mở tự do ---
                        // Trang và tài nguyên tĩnh (frontend). "/*.html" = mọi file .html ở thư mục gốc.
                        .requestMatchers("/", "/*.html", "/css/**", "/js/**", "/assets/**", "/img/**", "/favicon.ico")
                        .permitAll()
                        // Đăng nhập / làm mới / đăng xuất (dùng cookie, chưa có access token).
                        .requestMatchers("/api/auth/login", "/api/auth/refresh", "/api/auth/logout").permitAll()
                        // Danh sách tài khoản dùng thử, chỉ có dữ liệu ở profile demo (DemoAccountController).
                        .requestMatchers("/api/auth/demo-accounts").permitAll()
                        // Tài liệu API (springdoc) + trang lỗi mặc định của Spring.
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/error").permitAll()
                        // --- Chỉ cần đăng nhập (mọi vai trò): me, đổi mật khẩu / PIN, đổi người ---
                        .requestMatchers("/api/auth/**").authenticated()
                        // --- Phân quyền theo vai trò (chép từ bản gốc, cùng thứ tự) ---
                        .requestMatchers("/api/admin/**").hasRole(ADMIN)
                        .requestMatchers("/api/reports/**").hasRole(OWNER)
                        .requestMatchers("/api/activity/orders/**").hasRole(OWNER)
                        .requestMatchers("/api/activity/**").hasAnyRole(OWNER, ADMIN)
                        .requestMatchers(HttpMethod.POST, "/api/orders/*/cancel").hasRole(OWNER)
                        .requestMatchers(HttpMethod.POST, "/api/inventory/adjustments").hasRole(OWNER)
                        .requestMatchers(HttpMethod.POST, "/api/categories/**", "/api/suppliers/**",
                                "/api/products/**", "/api/sellers/**").hasRole(OWNER)
                        .requestMatchers(HttpMethod.PUT, "/api/categories/**", "/api/suppliers/**",
                                "/api/products/**", "/api/sellers/**").hasRole(OWNER)
                        .requestMatchers(HttpMethod.DELETE, "/api/categories/**", "/api/suppliers/**",
                                "/api/products/**", "/api/sellers/**").hasRole(OWNER)
                        .requestMatchers("/api/**").hasAnyRole(OWNER, STAFF)
                        .anyRequest().authenticated())
                // Lỗi xác thực / thiếu quyền -> chuyển cho GlobalExceptionHandler (null = không có controller nào).
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, e) -> resolver.resolveException(request, response, null, e))
                        .accessDeniedHandler((request, response, e) -> resolver.resolveException(request, response, null, e)))
                // Gắn bộ lọc JWT trước bộ lọc đăng nhập mặc định của Spring Security.
                .addFilterBefore(new JwtAuthFilter(jwtService, accountRepository, resolver),
                        UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}

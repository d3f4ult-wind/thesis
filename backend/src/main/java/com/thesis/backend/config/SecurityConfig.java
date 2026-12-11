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
 *        POST /api/orders/{id}/cancel           -> chỉ OWNER (huỷ đơn)
 *        POST /api/inventory/adjustments        -> chỉ OWNER (kiểm kê / điều chỉnh tồn)
 *        POST/PUT/DELETE nhóm hàng, NPP, sản phẩm, người bán -> chỉ OWNER
 *        /api/** còn lại                        -> OWNER hoặc STAFF (ADMIN KHÔNG được bán hàng / xem kho)
 *   3. Trang tĩnh (*.html, css, js) mở tự do: trình duyệt không gửi JWT khi mở trang, nên trang tự gọi
 *      /api/auth/me để biết đã đăng nhập chưa (js/layout.js) – trang không chứa dữ liệu nên mở không sao (R17).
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
                .authorizeHttpRequests(auth -> auth
                        // --- Mở tự do ---
                        // Trang và tài nguyên tĩnh (frontend). "/*.html" = mọi file .html ở thư mục gốc.
                        .requestMatchers("/", "/*.html", "/css/**", "/js/**", "/assets/**", "/img/**", "/favicon.ico")
                        .permitAll()
                        // Đăng nhập / làm mới / đăng xuất (dùng cookie, chưa có access token).
                        .requestMatchers("/api/auth/login", "/api/auth/refresh", "/api/auth/logout").permitAll()
                        // Tài liệu API (springdoc) + trang lỗi mặc định của Spring.
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/error").permitAll()
                        // --- Chỉ cần đăng nhập (mọi vai trò): me, đổi mật khẩu / PIN, đổi người ---
                        .requestMatchers("/api/auth/**").authenticated()
                        // --- Phân quyền theo vai trò (chép từ bản gốc, cùng thứ tự) ---
                        .requestMatchers("/api/admin/**").hasRole(ADMIN)
                        .requestMatchers("/api/reports/**").hasRole(OWNER)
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

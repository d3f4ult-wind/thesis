package com.thesis.backend.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.thesis.backend.middleware.JwtAuthenticationFilter;
import com.thesis.backend.service.auth.JWTService;
import com.thesis.backend.service.cache.CacheService;

/**
 * BẢO VỆ API: địa chỉ nào cần đăng nhập, trang web nào được gọi vào.
 *
 * Mặc định MỌI địa chỉ đều cần đăng nhập, chỉ mở vài cái liệt kê ở dưới. Làm kiểu ngược lại (mặc định mở, nhớ cái nào
 * thì đóng) là sẽ có ngày quên. Đăng nhập rồi thì được làm gì là việc của từng service, xem ShopServiceExtension.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {
    /** Chỉ ba địa chỉ này gọi được khi chưa đăng nhập. /error là trang báo lỗi có sẵn của Spring. */
    private static final String[] PUBLIC_PATHS = { "/auth/login", "/auth/refresh", "/auth/logout", "/error" };

    /** Trang liệt kê mọi API để lập trình viên bấm thử, chỉ có khi SWAGGER_ENABLED=true. */
    private static final String[] SWAGGER_PATHS = { "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html" };

    @Value("${cors.allowed-origins}")
    private String _allowedOrigins;

    @Value("${springdoc.api-docs.enabled}")
    private boolean _swaggerEnabled;

    /**
     * Tắt CSRF vì mọi API đều cần vé trong header Authorization, trang web lạ không tự gắn header này được.
     * Riêng /auth/refresh dùng cookie, đã chặn bằng SameSite=Strict và danh sách trang được phép ở dưới.
     *
     * Cú pháp: @Bean = Spring giữ đối tượng hàm này trả về và dùng nó ở nơi cần.
     */
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JWTService jwtService, CacheService cacheService)
            throws Exception {
        return http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(PUBLIC_PATHS).permitAll();
                    if (_swaggerEnabled) {
                        auth.requestMatchers(SWAGGER_PATHS).permitAll();
                    }
                    auth.anyRequest().authenticated();
                })
                .addFilterBefore(new JwtAuthenticationFilter(jwtService, cacheService),
                        UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .build();
    }

    /**
     * CORS: danh sách trang web được phép gọi vào API từ trình duyệt.
     *
     * Bản cũ để dấu * (mọi trang) kèm cho gửi cookie, nghĩa là người dùng mở nhầm một trang lạ thì trang đó gọi được
     * /auth/refresh và lấy được vé của họ. Giờ chỉ nhận đúng địa chỉ của giao diện, viết ở CORS_ALLOWED_ORIGINS.
     *
     * @throws IllegalStateException khi ai đó đặt lại dấu *, dừng ngay lúc khởi động
     */
    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        List<String> origins = Arrays.stream(_allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();

        if (origins.isEmpty() || origins.stream().anyMatch(origin -> origin.contains("*"))) {
            throw new IllegalStateException("CORS_ALLOWED_ORIGINS phải ghi rõ địa chỉ giao diện, "
                    + "ví dụ http://localhost:3001, không dùng dấu *.");
        }

        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(origins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}

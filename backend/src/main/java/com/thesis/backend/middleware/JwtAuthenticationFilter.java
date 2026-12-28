package com.thesis.backend.middleware;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import com.thesis.backend.service.auth.JWTService.JWTServiceExtension;
import com.thesis.backend.service.auth.JWTService;
import com.thesis.backend.service.cache.CacheService;
import com.thesis.backend.shared.constant.CacheKey;
import com.thesis.backend.shared.controller.UserHeader;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * ĐỌC VÉ VÀO CỬA ở mỗi yêu cầu, chạy trước mọi controller.
 *
 * Vé phải đúng chữ ký VÀ còn nằm trong Redis. Chỉ kiểm chữ ký thì khoá tài khoản xong người ta vẫn dùng được tới khi
 * vé hết hạn. Có thêm bước tra Redis thì khoá là mất quyền ngay ở yêu cầu kế tiếp.
 *
 * Vé sai thì ở đây không báo lỗi, chỉ coi như chưa đăng nhập, rồi SecurityConfig trả về 401.
 */
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JWTService _jwtService;
    private final CacheService _cacheService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String accessToken = JWTServiceExtension.extractToken(request.getHeader(HttpHeaders.AUTHORIZATION));

        if (accessToken != null
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                UserHeader user = _jwtService.parseUser(accessToken);
                UUID accountId = _cacheService.get(CacheKey.AUTH_ACCESS_TOKEN + ":" + accessToken, UUID.class);

                if (accountId != null && Boolean.TRUE.equals(user.getIsActive())) {
                    UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                            user, null, List.of());
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            } catch (JwtException | IllegalArgumentException e) {
                SecurityContextHolder.clearContext();
            }
        }

        chain.doFilter(request, response);
    }
}

package com.thesis.backend.service.auth;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.thesis.backend.entity.account.Account;
import com.thesis.backend.shared.constant.Expiration;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * TẠO VÀ KIỂM TRA ACCESS TOKEN (JWT) – của bộ khung, sửa 25/12/2026.
 *
 * JWT là một chuỗi gồm 3 phần ngăn bởi dấu chấm: phần đầu . nội dung . chữ ký.
 * Nội dung AI CŨNG ĐỌC ĐƯỢC (chỉ mã hoá kiểu Base64), nhưng không sửa được: sửa một ký tự thì chữ ký không khớp nữa.
 * Muốn tạo được chữ ký đúng phải biết JWT_SECRET, chuỗi này chỉ máy chủ có.
 *
 * Nội dung token chỉ còn 2 thứ (trước đây có cả SĐT, vai trò, trạng thái khoá):
 *   id  : mã tài khoản
 *   ver : số phiên bản đăng nhập – đổi mật khẩu thì số trong CSDL tăng, token cũ mang số cũ sẽ bị từ chối
 * Bỏ SĐT vì ai nhặt được token cũng đọc ra. Bỏ vai trò vì vai trò luôn đọc lại từ CSDL ở mỗi yêu cầu (JwtAuthFilter),
 * để trong token chỉ dễ gây hiểu nhầm là lấy quyền từ token.
 */
@Service
public class JWTService {
    /** Tên các trường trong nội dung token. */
    public static final String CLAIM_ID = "id";
    public static final String CLAIM_VERSION = "ver";

    @Value("${jwt.secret}")
    private String jwtSecret;

    /**
     * Khoá để ký và kiểm tra chữ ký, tạo từ JWT_SECRET.
     * Keys.hmacShaKeyFor từ chối khoá ngắn hơn 32 byte (256 bit), và tự chọn HS256 / HS384 / HS512 theo độ dài khoá.
     */
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Tạo access token cho một tài khoản, dùng được 15 phút.
     *
     * Ví dụ: generateAccessToken(tài khoản của Mẹ) -> "eyJhbGciOi..." (nội dung {"id":"...0002","ver":3,"iat":...,"exp":...})
     */
    public String generateAccessToken(Account account) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .claim(CLAIM_ID, account.getId().toString())
                .claim(CLAIM_VERSION, account.getSessionVersion())
                .issuedAt(new Date(now))                                          // iat: lúc tạo
                .expiration(new Date(now + Expiration.JWT_ACCESS_TOKEN_MS))       // exp: lúc hết hạn
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * Đọc nội dung token, đồng thời kiểm tra chữ ký và hạn dùng.
     *
     * @throws io.jsonwebtoken.JwtException nếu token bị sửa, ký bằng khoá khác, hoặc đã hết hạn
     */
    public Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}

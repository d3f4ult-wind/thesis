package com.thesis.backend.dto.auth.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Dữ liệu gửi lên khi đăng nhập: POST /api/auth/login  {"phone":"0900000002","password":"me123","rememberMe":true}
 * (bộ khung; @Data của Lombok tự sinh getter/setter, ví dụ getPhone()).
 */
@Data
public class LoginRequest {
    // (25/12/2026) Giới hạn độ dài: SĐT được dùng làm khoá trong bộ đếm số lần sai, không cho gửi chuỗi dài vô hạn.
    @NotBlank(message = ErrorMessage.AUTH_EMPTY_PHONE)
    @Size(max = 20)
    @JsonProperty("phone")
    private String phone;

    @NotBlank(message = ErrorMessage.AUTH_EMPTY_PASSWORD)
    @Size(max = 200)
    @JsonProperty("password")
    private String password;

    /**
     * Ô "Ghi nhớ đăng nhập" ở login.html (thêm khi refactor – REFACTOR.md R08).
     * true  -> cookie refresh_token có hạn 7 ngày: đóng trình duyệt mở lại vẫn còn đăng nhập.
     * false / không gửi -> cookie "phiên": đóng trình duyệt là mất, phải đăng nhập lại
     * (giống bản gốc: không tích "ghi nhớ" thì phiên chỉ sống tới khi đóng trình duyệt).
     * Dùng Boolean (có thể null) thay vì boolean để client không gửi cũng không lỗi.
     */
    @JsonProperty("rememberMe")
    private Boolean rememberMe;
}

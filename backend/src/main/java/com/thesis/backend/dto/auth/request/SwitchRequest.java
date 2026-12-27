package com.thesis.backend.dto.auth.request;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Đổi người đang dùng máy bằng PIN (D15): POST /api/auth/switch
 * Ví dụ: {"userId":"00000000-0000-0000-0000-000000000002","pin":"2222"}
 *
 * Bản gốc: userId kiểu Long. Bảng account của bộ khung dùng UUID nên nay là UUID (REFACTOR.md R05);
 * tên trường "userId" giữ nguyên để frontend ít phải sửa.
 *
 * @param userId id tài khoản muốn đổi sang (lấy từ GET /api/auth/switchable-users)
 * @param pin    PIN của người đó
 */
// record (Java 16+): class chỉ chứa dữ liệu, Java tự sinh constructor + hàm đọc userId(), pin().
// @NotNull / @NotBlank: ràng buộc kiểm tra khi controller có @Valid – sai thì trả 400 VALIDATION_ERROR.
public record SwitchRequest(@NotNull UUID userId, @NotBlank @Size(max = 20) String pin) {
}

package com.thesis.backend.dto.seller.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

// Tách từ SellerController của dự án gốc (REFACTOR.md R02).
/**
 * Dữ liệu gửi lên khi thêm / sửa người bán. Ví dụ: {"name":"Con gái","active":true}
 *
 * @param name   tên, bắt buộc, tối đa 50 ký tự (@Size(max = 50))
 * @param active không bắt buộc; Boolean (chữ hoa) để có thể null = "không đổi"
 */
public record SellerRequest(@NotBlank @Size(max = 50) String name, Boolean active) {
}

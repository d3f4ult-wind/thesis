package com.thesis.backend.dto.seller.response;

import com.thesis.backend.entity.seller.Seller;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

// Tách từ SellerController của dự án gốc (REFACTOR.md R02).
/**
 * Dữ liệu trả về. Ví dụ: {"id":3,"name":"Con gái","active":true}
 */
public record SellerResponse(Long id, String name, boolean active) {
    /** Đổi entity Seller -> DTO trả về. "static" để gọi được SellerResponse.from(s). */
    public static SellerResponse from(Seller s) {
        return new SellerResponse(s.getId(), s.getName(), s.isActive());
    }
}

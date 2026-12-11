package com.thesis.backend.shared.controller;

import java.util.UUID;

import org.springframework.security.core.AuthenticatedPrincipal;

import com.thesis.backend.entity.account.Account;
import com.thesis.backend.entity.account.Role;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * "NGƯỜI ĐANG ĐĂNG NHẬP" của yêu cầu hiện tại (bộ khung), thay cho AppUserPrincipal của dự án gốc (REFACTOR.md R16).
 *
 * Ai tạo ra nó?
 *   - middleware/JwtAuthFilter: giải mã JWT -> ĐỌC LẠI tài khoản từ CSDL -> tạo UserHeader (from(account))
 *     rồi đặt vào SecurityContext. Vì đọc lại từ CSDL nên vai trò / trạng thái khoá luôn mới nhất (R10).
 *   - BaseController.getUserHeader(): lấy từ SecurityContext (hoặc tự giải mã JWT nếu chưa có).
 * Controller lấy bằng annotation:  public X create(..., @AuthenticationPrincipal UserHeader me) { me.getSellerId() ... }
 *
 * "implements AuthenticatedPrincipal": để Spring Security gọi getName() ra số điện thoại (thay vì in cả đối tượng).
 * Chuỗi rỗng "" (không phải null) là giá trị mặc định cho người chưa đăng nhập – giữ cách làm của bộ khung.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserHeader implements AuthenticatedPrincipal {
    /** id tài khoản (UUID dạng chuỗi). "" = chưa đăng nhập. */
    @Builder.Default
    private String id = "";

    /** Số điện thoại đăng nhập. */
    @Builder.Default
    private String phone = "";

    /** Mã bit vai trò, ví dụ "010" (xem entity/account/Role). */
    @Builder.Default
    private String roleCode = "";

    @Builder.Default
    private Boolean isActive = false;

    /** Tên hiển thị, ví dụ "Mẹ" (thêm cho cửa hàng). */
    @Builder.Default
    private String displayName = "";

    /** Người bán gắn với tài khoản – đơn hàng ghi theo id này. null với ADMIN / chưa đăng nhập. */
    private Long sellerId;

    /**
     * Tạo từ entity tài khoản (dữ liệu mới nhất trong CSDL).
     *
     * @param a tài khoản vừa đọc từ CSDL
     * @return thông tin người đang đăng nhập (không chứa mật khẩu / PIN)
     */
    public static UserHeader from(Account a) {
        return UserHeader.builder()
                .id(a.getId().toString())
                .phone(a.getPhone())
                .roleCode(a.getRoleCode())
                .isActive(a.active())
                .displayName(a.getDisplayName())
                .sellerId(a.getSellerId())
                .build();
    }

    /** Vai trò dạng enum, null nếu chưa đăng nhập / mã lạ. */
    public Role role() {
        return Role.fromCode(roleCode);
    }

    /** id dạng UUID, null nếu chưa đăng nhập. */
    public UUID accountId() {
        return id == null || id.isBlank() ? null : UUID.fromString(id);
    }

    /** Tên dùng cho Spring Security / nhật ký: số điện thoại. */
    @Override
    public String getName() {
        return phone;
    }
}

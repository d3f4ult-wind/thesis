package com.thesis.backend.service.account;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.enums.ERole;

/**
 * Đọc chuỗi vai trò. "10" = chủ, "01" = nhân viên, "11" = cả hai (coi như chủ).
 * Lưu bằng chuỗi 0 và 1 để sau này thêm vai trò mới chỉ cần thêm một ký tự, không phải thêm cột.
 */
public final class RoleService {
    public static final String ROLE_CODE_PATTERN = "^[01]+$";

    private RoleService() {
    }

    public static boolean hasRole(String roleCode, ERole role) {
        return roleCode != null
                && role.getValue() < roleCode.length()
                && roleCode.charAt(role.getValue()) == '1';
    }

    /**
     * Kiểm tra chuỗi vai trò trước khi lưu.
     *
     * @throws ResponseStatusException 400 khi sai độ dài, hoặc không có vai trò nào ("00"): người như vậy vào app
     *                                 thấy trang trống, không biết vì sao
     */
    public static void checkRoleCode(String roleCode) {
        if (roleCode.length() != ERole.values().length || roleCode.indexOf('1') < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.SHOP_ROLE_INVALID);
        }
    }
}

package com.thesis.backend.service.account;

import java.util.Arrays;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.enums.ERole;

public final class RoleService {
    public static final String ROLE_CODE_PATTERN = "^[01]+$";

    private RoleService() {
    }

    public static boolean hasRole(String roleCode, ERole role) {
        return roleCode != null
                && role.getValue() < roleCode.length()
                && roleCode.charAt(role.getValue()) == '1';
    }

    public static boolean hasCommonRole(String firstRoleCode, String secondRoleCode) {
        return Arrays.stream(ERole.values())
                .anyMatch(role -> hasRole(firstRoleCode, role) && hasRole(secondRoleCode, role));
    }

    public static void checkRoleCode(String roleCode) {
        if (roleCode.length() != ERole.values().length) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.SHOP_ROLE_INVALID);
        }
    }
}

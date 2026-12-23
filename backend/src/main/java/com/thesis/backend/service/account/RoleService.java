package com.thesis.backend.service.account;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.ERole;

public final class RoleService {
    public static final int ROLE_COUNT = ERole.values().length;

    private RoleService() {
    }

    public static void checkAdminRole(UserHeader user) {
        if (!hasRole(user.getRoleCode(), ERole.ADMIN)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorMessage.ACCOUNT_FORBIDDEN);
        }
    }

    public static boolean hasRole(String roleCode, ERole role) {
        return roleCode != null
                && role.getValue() < roleCode.length()
                && roleCode.charAt(role.getValue()) == '1';
    }

    public static boolean hasAnyRole(String roleCode, ERole... roles) {
        for (ERole role : roles) {
            if (hasRole(roleCode, role))
                return true;
        }
        return false;
    }

    public static boolean hasAllRoles(String roleCode, ERole... roles) {
        for (ERole role : roles) {
            if (!hasRole(roleCode, role))
                return false;
        }
        return true;
    }

    public static List<ERole> getRoles(String roleCode) {
        List<ERole> roles = new ArrayList<>();
        for (ERole role : ERole.values()) {
            if (hasRole(roleCode, role))
                roles.add(role);
        }
        return roles;
    }

    public static String toRoleCode(ERole... roles) {
        int length = 0;
        for (ERole role : roles) {
            length = Math.max(length, role.getValue() + 1);
        }
        char[] chars = new char[length];
        Arrays.fill(chars, '0');
        for (ERole role : roles) {
            chars[role.getValue()] = '1';
        }
        return new String(chars);
    }

    public static String addRole(String roleCode, ERole role) {
        StringBuilder sb = new StringBuilder(roleCode == null ? "" : roleCode);
        while (sb.length() <= role.getValue()) {
            sb.append('0');
        }
        sb.setCharAt(role.getValue(), '1');
        return sb.toString();
    }

    public static String removeRole(String roleCode, ERole role) {
        if (!hasRole(roleCode, role))
            return roleCode == null ? "" : roleCode;
        StringBuilder sb = new StringBuilder(roleCode);
        sb.setCharAt(role.getValue(), '0');
        return sb.toString();
    }
}

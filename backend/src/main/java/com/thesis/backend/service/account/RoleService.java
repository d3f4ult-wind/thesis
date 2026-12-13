package com.thesis.backend.service.account;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.shared.constant.ErrorMessage;

public final class RoleService {
    public static final int ROLE_ADMIN = 0;
    public static final int ROLE_MANAGE = 1;
    public static final int ROLE_SALE = 2;

    // tăng giá trị này mỗi khi thêm role
    public static final int ROLE_COUNT = 3;

    private RoleService() {
    }

    public static boolean hasRole(String roleCode, int role) {
        return roleCode != null
                && role >= 0
                && role < roleCode.length()
                && roleCode.charAt(role) == '1';
    }

    public static boolean hasAnyRole(String roleCode, int... roles) {
        for (int role : roles) {
            if (hasRole(roleCode, role))
                return true;
        }
        return false;
    }

    public static boolean hasAllRoles(String roleCode, int... roles) {
        for (int role : roles) {
            if (!hasRole(roleCode, role))
                return false;
        }
        return true;
    }

    public static List<Integer> getRoles(String roleCode) {
        List<Integer> roles = new ArrayList<>();
        for (int role = 0; role < ROLE_COUNT; role++) {
            if (hasRole(roleCode, role))
                roles.add(role);
        }
        return roles;
    }

    public static String toRoleCode(int... roles) {
        int length = 0;
        for (int role : roles) {
            validateRole(role);
            length = Math.max(length, role + 1);
        }
        char[] chars = new char[length];
        Arrays.fill(chars, '0');
        for (int role : roles) {
            chars[role] = '1';
        }
        return new String(chars);
    }

    public static String addRole(String roleCode, int role) {
        validateRole(role);
        StringBuilder sb = new StringBuilder(roleCode == null ? "" : roleCode);
        while (sb.length() <= role) {
            sb.append('0');
        }
        sb.setCharAt(role, '1');
        return sb.toString();
    }

    public static String removeRole(String roleCode, int role) {
        validateRole(role);
        if (!hasRole(roleCode, role))
            return roleCode == null ? "" : roleCode;
        StringBuilder sb = new StringBuilder(roleCode);
        sb.setCharAt(role, '0');
        return sb.toString();
    }

    private static void validateRole(int role) {
        if (role < 0 || role >= ROLE_COUNT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.ACCOUNT_ROLE_INVALID);
        }
    }
}

package com.thesis.backend.service.auth;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.web.server.ResponseStatusException;

/** Luật đặt mật khẩu và mã PIN. @ParameterizedTest = chạy cùng một test với từng giá trị trong danh sách. */
class SecretRulesTest {
    private static final String PHONE = "0912345678";

    @ParameterizedTest
    @ValueSource(strings = { "1234567", "12345678", "87654321", "aaaaaaaa", "matkhau123", "Password1", "a0912345678" })
    @DisplayName("Mật khẩu ngắn, dễ đoán hoặc chứa số điện thoại thì bị từ chối")
    void rejectsWeakPasswords(String password) {
        assertThatThrownBy(() -> SecretRules.checkPassword(password, PHONE))
                .isInstanceOf(ResponseStatusException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = { "gachmen trang nha", "vua xi mang 7", "Bố mẹ bán gạch" })
    @DisplayName("Mật khẩu ghép vài từ thì được, kể cả có dấu tiếng Việt")
    void acceptsPhrases(String password) {
        assertThatCode(() -> SecretRules.checkPassword(password, PHONE)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Mật khẩu có dấu tính theo byte, quá 72 byte thì từ chối thay vì lẳng lặng cắt bớt")
    void rejectsPasswordsLongerThanBcryptCanRead() {
        // Chữ "ố" tốn 3 byte, 25 chữ là 75 byte
        assertThatThrownBy(() -> SecretRules.checkPassword("ốộ".repeat(13), PHONE))
                .isInstanceOf(ResponseStatusException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = { "1111", "1234", "4321", "456789" })
    @DisplayName("PIN lặp hoặc liên tiếp thì bị từ chối")
    void rejectsWeakPins(String pin) {
        assertThatThrownBy(() -> SecretRules.checkPin(pin)).isInstanceOf(ResponseStatusException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = { "2580", "1357", "990011" })
    @DisplayName("PIN bình thường thì được")
    void acceptsNormalPins(String pin) {
        assertThatCode(() -> SecretRules.checkPin(pin)).doesNotThrowAnyException();
    }
}

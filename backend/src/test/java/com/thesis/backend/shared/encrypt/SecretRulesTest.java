package com.thesis.backend.shared.encrypt;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * UNIT TEST: quy tắc đặt mật khẩu và PIN (25/12/2026) – SecretRules.
 */
class SecretRulesTest {

    private static final String PHONE = "0900000002";

    // @ParameterizedTest + @ValueSource: chạy cùng một ca test nhiều lần, mỗi lần với một giá trị trong danh sách.
    @ParameterizedTest
    @ValueSource(strings = {"1234567", "12345678", "87654321", "aaaaaaaa", "Password123", "MATKHAU123", "me0900000002", "        "})
    void weakPasswordsAreRejected(String password) {
        assertThatThrownBy(() -> SecretRules.requireGoodPassword(password, PHONE)).hasMessageContaining("ật khẩu");
    }

    @ParameterizedTest
    @ValueSource(strings = {"meo muop 1970", "hoa giấy trước nhà", "Xk29vmQp"})
    void goodPasswordsAreAccepted(String password) {
        assertThatCode(() -> SecretRules.requireGoodPassword(password, PHONE)).doesNotThrowAnyException();
    }

    /** 72 chữ "a" + khác nhau thì được, nhưng 40 chữ "ấ" = 120 byte thì quá giới hạn của BCrypt. */
    @Test
    void limitIsCountedInBytesNotLetters() {
        String exactly72Bytes = "ab1".repeat(24);
        assertThatCode(() -> SecretRules.requireGoodPassword(exactly72Bytes, PHONE)).doesNotThrowAnyException();
        // Băm thử thật: chuỗi đã qua kiểm tra thì BCrypt không được báo lỗi.
        assertThatCode(() -> Encrypt.encode(exactly72Bytes)).doesNotThrowAnyException();
        assertThatThrownBy(() -> SecretRules.requireGoodPassword("ấm ".repeat(20), PHONE)).hasMessageContaining("quá dài");
    }

    @ParameterizedTest
    @ValueSource(strings = {"1111", "000000", "1234", "456789", "4321", "9876"})
    void easyPinsAreRejected(String pin) {
        assertThatThrownBy(() -> SecretRules.requireGoodPin(pin)).hasMessageContaining("dễ đoán");
    }

    @ParameterizedTest
    @ValueSource(strings = {"2580", "1357", "197005", "1122"})
    void otherPinsAreAccepted(String pin) {
        assertThatCode(() -> SecretRules.requireGoodPin(pin)).doesNotThrowAnyException();
    }
}

package com.thesis.backend.shared.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

/** Phép tính tiền. Không cần database nên chạy trong chớp mắt. */
class MoneyTest {
    @Test
    @DisplayName("Thành tiền = đơn giá x số lượng, có cả số lượng lẻ")
    void multipliesPriceByQuantity() {
        assertThat(Money.lineTotal(180_000, new BigDecimal("2.55"))).isEqualTo(459_000);
        assertThat(Money.lineTotal(500_000, new BigDecimal("3"))).isEqualTo(1_500_000);
    }

    @Test
    @DisplayName("Lẻ từ nửa đồng thì làm tròn lên, dưới nửa đồng thì bỏ")
    void roundsHalfUp() {
        // 333.333 x 0,05 = 16.666,65 -> 16.667
        assertThat(Money.lineTotal(333_333, new BigDecimal("0.05"))).isEqualTo(16_667);
        // 10.001 x 0,01 = 100,01 -> 100
        assertThat(Money.lineTotal(10_001, new BigDecimal("0.01"))).isEqualTo(100);
        // 50 x 0,01 = 0,5 -> 1
        assertThat(Money.lineTotal(50, new BigDecimal("0.01"))).isEqualTo(1);
    }

    @Test
    @DisplayName("Tổng quá 1.000 tỷ thì báo lỗi, đúng 1.000 tỷ thì vẫn được")
    void rejectsTooLargeTotal() {
        assertThat(Money.checkTotal(new BigDecimal("1000000000000"))).isEqualTo(1_000_000_000_000L);
        assertThatThrownBy(() -> Money.checkTotal(new BigDecimal("1000000000001")))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    @DisplayName("Viết tiền và số lượng theo kiểu Việt Nam")
    void formatsForVietnamese() {
        assertThat(Money.format(1_390_000)).isEqualTo("1.390.000 đ");
        assertThat(Money.formatQuantity(new BigDecimal("2.50"))).isEqualTo("2,5");
        assertThat(Money.formatQuantity(new BigDecimal("100.00"))).isEqualTo("100");
    }
}

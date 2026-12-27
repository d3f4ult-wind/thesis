package com.thesis.backend.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

/**
 * UNIT TEST: chạy thật với cấu hình không an toàn thì app phải từ chối khởi động (25/12/2026).
 * MockEnvironment: "cấu hình giả" của Spring Test, muốn đặt giá trị nào thì đặt.
 */
class StartupSafetyCheckTest {

    /** Cấu hình an toàn, từng ca test sẽ đổi một chỗ thành không an toàn. */
    private static MockEnvironment safeProduction() {
        return new MockEnvironment()
                .withProperty("app.env", "production")
                .withProperty("jwt.secret", "9f2c4e7a1b8d3f60a5c7e9b1d4f6a8c0")
                .withProperty("spring.datasource.username", "qlbh_app");
    }

    @Test
    void safeConfigurationStarts() {
        new StartupSafetyCheck(safeProduction()).check();   // không ném lỗi là đạt
    }

    @Test
    void unsafeProductionRefusesToStart() {
        assertRefused(safeProduction().withProperty("jwt.secret", "doi-chuoi-nay-thanh-chuoi-ngau-nhien-dai-it-nhat-32-ky-tu"), "chuỗi mẫu");
        assertRefused(safeProduction().withProperty("jwt.secret", "ngan-qua"), "ngắn hơn 32");
        assertRefused(safeProduction().withProperty("spring.datasource.username", "root"), "root");
        assertRefused(safeProduction().withProperty("spring.datasource.password", "DOI_MAT_KHAU_QLBH_APP"), "MYSQL_PASSWORD");
        MockEnvironment demo = safeProduction();
        demo.setActiveProfiles("demo");
        assertRefused(demo, "demo");
    }

    /** Lúc lập trình thì chỉ cảnh báo, vẫn chạy bình thường. */
    @Test
    void developmentOnlyWarns() {
        MockEnvironment dev = safeProduction().withProperty("app.env", "development")
                .withProperty("spring.datasource.username", "root");
        new StartupSafetyCheck(dev).check();
        assertThat(new StartupSafetyCheck(dev).findProblems()).hasSize(1);
    }

    private static void assertRefused(MockEnvironment env, String expectedText) {
        assertThatThrownBy(() -> new StartupSafetyCheck(env).check())
                .isInstanceOf(IllegalStateException.class).hasMessageContaining(expectedText);
    }
}

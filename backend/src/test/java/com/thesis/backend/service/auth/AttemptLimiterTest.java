package com.thesis.backend.service.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.thesis.backend.service.cache.CacheService;
import com.thesis.backend.shared.constant.CacheKey;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * UNIT TEST: bộ đếm số lần thử sai (25/12/2026) – AttemptLimiter + CacheService.increment.
 */
class AttemptLimiterTest {

    private final CacheService cache = new CacheService(JsonMapper.builder().build());
    private final AttemptLimiter limiter = new AttemptLimiter(cache);
    private final AttemptLimiter.Rule rule =
            new AttemptLimiter.Rule("thu", 3, Duration.ofHours(1), 5, "BI_KHOA", "Thử lại sau %s.");
    private final AttemptLimiter.Counter counter = new AttemptLimiter.Counter(rule, "ai-do");

    /** Sai liên tiếp cho tới khi bị khoá, rồi trả về số phút bị khoá. */
    private long minutesBlockedAfterFailing() {
        // do ... while: chạy thân vòng lặp ít nhất một lần, còn đúng điều kiện thì chạy tiếp.
        boolean blocked;
        do {
            limiter.begin(counter);
            blocked = limiter.failed(counter);
        } while (!blocked);
        String key = CacheKey.ATTEMPT_BLOCKED + ":thu:ai-do";
        long minutes = Math.round(cache.timeLeft(key).toSeconds() / 60.0);
        cache.delete(key);   // giả như đã chờ hết thời gian khoá, để thử lần khoá tiếp theo
        return minutes;
    }

    /** Càng tái phạm khoá càng lâu: 5 phút, 15 phút, 1 giờ, 24 giờ, rồi giữ 24 giờ. */
    @Test
    void blockGetsLongerEachTime() {
        assertThat(minutesBlockedAfterFailing()).isEqualTo(5);
        assertThat(minutesBlockedAfterFailing()).isEqualTo(15);
        assertThat(minutesBlockedAfterFailing()).isEqualTo(60);
        assertThat(minutesBlockedAfterFailing()).isEqualTo(24 * 60);
        assertThat(minutesBlockedAfterFailing()).isEqualTo(24 * 60);
    }

    /** Lượt ĐÚNG được trả lại, nên dùng đúng bao nhiêu lần cũng không bị khoá. */
    @Test
    void successfulTriesAreNotCounted() {
        for (int i = 0; i < 20; i++) {
            limiter.begin(counter);
            limiter.refund(counter);
        }
        limiter.begin(counter);
        assertThat(limiter.failed(counter)).isFalse();
    }

    /** Đang bị khoá mà bấm thử liên tục thì các ô đếm khác không bị tăng theo. */
    @Test
    void blockedTriesDoNotFillOtherCounters() {
        AttemptLimiter.Counter other = new AttemptLimiter.Counter(
                new AttemptLimiter.Rule("khac", 3, Duration.ofHours(1), 5, "KHAC", "%s"), "may-nay");
        for (int i = 0; i < 3; i++) {
            limiter.begin(counter);
            limiter.failed(counter);
        }
        for (int i = 0; i < 10; i++) {
            assertThatThrownBy(() -> limiter.begin(counter, other)).hasMessageContaining("5 phút");
        }
        limiter.begin(other);   // không ném lỗi = ô "khac" vẫn còn trống
    }
}

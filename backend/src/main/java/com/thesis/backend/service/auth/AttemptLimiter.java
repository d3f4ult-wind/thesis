package com.thesis.backend.service.auth;

import java.time.Duration;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.service.cache.CacheService;
import com.thesis.backend.shared.constant.CacheKey;
import com.thesis.backend.shared.constant.ErrorMessage;

import lombok.RequiredArgsConstructor;

/**
 * ĐẾM SỐ LẦN GÕ SAI, chống dò mật khẩu và mã PIN.
 *
 * Cách dùng luôn theo ba bước:
 *   1. begin(...)  TRƯỚC khi so mật khẩu: xin một lượt thử, hết lượt thì báo lỗi 429
 *   2. sai  -> failed(...): đủ số lần thì khoá
 *   3. đúng -> clear(...): xoá bộ đếm
 *
 * Vì sao phải đếm TRƯỚC khi so: so một mật khẩu mất khoảng 0,3 giây. Kẻ dò gửi 100 yêu cầu cùng lúc mà đếm sau thì
 * cả 100 đều kịp so xong trước khi bộ đếm lên tới 5.
 *
 * Khoá lâu dần: 5 phút, 15 phút, 1 giờ, rồi 24 giờ. PIN 4 số có 10.000 khả năng, mỗi ngày chỉ thử được khoảng 20 số.
 *
 * Bộ đếm nằm ở Redis nên khởi động lại máy chủ vẫn còn, và chạy nhiều máy chủ thì vẫn đếm chung.
 */
@Service
@RequiredArgsConstructor
public class AttemptLimiter {
    private static final Duration FIRST_BLOCK = Duration.ofMinutes(5);
    /** Khoá lần thứ nhất nhân 1, thứ hai nhân 3, thứ ba nhân 12, từ lần thứ tư nhân 288 (5 phút thành 24 giờ). */
    private static final int[] BLOCK_STEPS = { 1, 3, 12, 288 };
    /** Các lần khoá trong 24 giờ được cộng dồn để lần sau khoá lâu hơn. */
    private static final Duration LEVEL_WINDOW = Duration.ofHours(24);

    private final CacheService _cacheService;

    /**
     * Một ô đếm: đếm việc gì, cho ai, tối đa mấy lần, trong bao lâu.
     *
     * "record" là kiểu lớp ngắn gọn của Java: chỉ chứa dữ liệu, tạo xong không đổi được.
     *
     * @param key ví dụ "pin:<id của Mẹ>", hoặc "login:0900000002|192.168.1.7"
     */
    public record Counter(String key, int max, Duration window) {
    }

    /**
     * Xin một lượt thử. Có thể xin ở nhiều ô cùng lúc, ví dụ vừa theo số điện thoại vừa theo máy.
     *
     * @throws ResponseStatusException 429 khi một ô đang bị khoá hoặc đã hết lượt
     */
    public void begin(Counter... counters) {
        // Xem hết các ô có đang khoá không rồi mới tăng, để người đang bị khoá bấm liên tục không làm đầy ô khác
        for (Counter counter : counters) {
            if (_cacheService.timeLeft(CacheKey.ATTEMPT_BLOCKED + ":" + counter.key()) != null) {
                throw blocked(counter);
            }
        }
        for (Counter counter : counters) {
            // increment ở Redis không bị chen ngang: 100 yêu cầu cùng lúc nhận về 100 con số khác nhau
            long count = _cacheService.increment(CacheKey.ATTEMPT_COUNT + ":" + counter.key(), counter.window());
            if (count > counter.max()) {
                throw blocked(counter);
            }
        }
    }

    /**
     * Lượt vừa xin là SAI. Ô nào đủ số lần thì bắt đầu khoá.
     *
     * @return true nếu đúng lúc này có ô vừa bị khoá, để nơi gọi ghi nhật ký đúng một lần
     */
    public boolean failed(Counter... counters) {
        boolean isJustBlocked = false;
        for (Counter counter : counters) {
            if (_cacheService.count(CacheKey.ATTEMPT_COUNT + ":" + counter.key()) < counter.max()) {
                continue;
            }
            String blockedKey = CacheKey.ATTEMPT_BLOCKED + ":" + counter.key();
            // setIfAbsent chỉ thành công với MỘT yêu cầu, nên năm lượt sai xong cùng lúc vẫn tính là một lần khoá
            if (!_cacheService.setIfAbsent(blockedKey, true, FIRST_BLOCK)) {
                continue;
            }
            long level = _cacheService.increment(CacheKey.ATTEMPT_LEVEL + ":" + counter.key(), LEVEL_WINDOW);
            int step = BLOCK_STEPS[(int) Math.min(level, BLOCK_STEPS.length) - 1];
            _cacheService.set(blockedKey, true, FIRST_BLOCK.multipliedBy(step));
            _cacheService.delete(CacheKey.ATTEMPT_COUNT + ":" + counter.key());
            isJustBlocked = true;
        }
        return isJustBlocked;
    }

    /** Gõ ĐÚNG: xoá bộ đếm và cả khoá đang có. */
    public void clear(Counter... counters) {
        for (Counter counter : counters) {
            _cacheService.delete(CacheKey.ATTEMPT_COUNT + ":" + counter.key());
            _cacheService.delete(CacheKey.ATTEMPT_LEVEL + ":" + counter.key());
            _cacheService.delete(CacheKey.ATTEMPT_BLOCKED + ":" + counter.key());
        }
    }

    /** Xoá mọi ô đếm có khoá bắt đầu bằng chuỗi này, ví dụ mọi máy từng gõ sai mật khẩu của một số điện thoại. */
    public void clearPrefix(String keyPrefix) {
        _cacheService.deleteByPrefix(CacheKey.ATTEMPT_COUNT + ":" + keyPrefix);
        _cacheService.deleteByPrefix(CacheKey.ATTEMPT_LEVEL + ":" + keyPrefix);
        _cacheService.deleteByPrefix(CacheKey.ATTEMPT_BLOCKED + ":" + keyPrefix);
    }

    /** Gõ đúng nhưng chỉ trả lại lượt vừa xin, các lần sai trước đó vẫn tính. Dùng cho ô đếm chung của cả một máy. */
    public void refund(Counter counter) {
        _cacheService.decrement(CacheKey.ATTEMPT_COUNT + ":" + counter.key());
    }

    private ResponseStatusException blocked(Counter counter) {
        Duration left = _cacheService.timeLeft(CacheKey.ATTEMPT_BLOCKED + ":" + counter.key());
        long seconds = left == null ? FIRST_BLOCK.toSeconds() : left.toSeconds();
        // Làm tròn lên: còn 61 giây thì báo 2 phút, để người dùng chờ đủ
        long minutes = Math.max(1, (seconds + 59) / 60);
        String wait = minutes < 120 ? minutes + " phút." : Math.round(minutes / 60.0) + " giờ.";
        return new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, ErrorMessage.AUTH_BLOCKED + wait);
    }
}

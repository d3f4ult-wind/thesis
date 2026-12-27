package com.thesis.backend.service.cache;

import java.time.Duration;
import java.time.Instant;

import org.springframework.stereotype.Service;

import tools.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Expiry;
import com.thesis.backend.shared.constant.CacheKey;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class CacheService {
    private final ObjectMapper _objectMapper;

    public record CacheEntry(
            String payload, // value dạng json
            Class<?> valueClass, // tên class (để log, debug)
            Instant createdAt, // thời điểm lưu
            Instant expiresAt, // thời điểm hết hạn
            long ttlNanos // thời gian sống - nano giây
    ) {
    }

    private final Cache<String, CacheEntry> _cache = Caffeine.newBuilder()
            .maximumSize(100_000)
            .expireAfter(new Expiry<String, CacheEntry>() {
                @Override
                public long expireAfterCreate(String key, CacheEntry entry, long currentTime) {
                    return entry.ttlNanos();
                }

                @Override
                public long expireAfterUpdate(String key, CacheEntry entry, long currentTime, long currentDuration) {
                    return entry.ttlNanos();
                }

                @Override
                public long expireAfterRead(String key, CacheEntry entry, long currentTime, long currentDuration) {
                    return currentDuration; // Không gia hạn thêm khi chỉ đọc
                }
            })
            .build();

    public <T> void set(String key, T value, Duration expiration) {
        if (key == null || key.isBlank() || value == null)
            return;
        if (expiration == null || expiration.isNegative() || expiration.isZero()) {
            expiration = CacheKey.DEFAULT_EXPIRATION;
        }
        try {
            String json = _objectMapper.writeValueAsString(value);
            Instant now = Instant.now();
            CacheEntry entry = new CacheEntry(
                    json,
                    value.getClass(),
                    now,
                    now.plus(expiration),
                    expiration.toNanos());
            _cache.put(key, entry);
        } catch (Exception e) {
            log.error("Failed to set cache | Key: {} | ValueType: {} | Expiration: {}",
                    key, value.getClass().getSimpleName(), expiration, e);
        }
    }

    /**
     * Cộng thêm vào một bộ đếm và trả về giá trị mới (25/12/2026 – dùng cho AttemptLimiter).
     *
     * Ví dụ: increment("attempt_count:pin:abc", 1, 24 giờ) -> 1, gọi lần nữa -> 2, rồi 3…
     *        Sau 24 giờ kể từ lần ĐẦU TIÊN, bộ đếm tự mất và lần gọi sau bắt đầu lại từ 1.
     *
     * Tại sao không viết get rồi set? Hai yêu cầu cùng đọc ra 3 rồi cùng ghi 4 thì mất một lần đếm. Hàm compute của Caffeine
     * khoá riêng ô nhớ đó trong lúc tính, nên hai yêu cầu cùng lúc vẫn ra 4 và 5.
     *
     * @param delta  số cộng thêm, âm là trừ bớt (không xuống dưới 0)
     * @param window bộ đếm sống bao lâu tính từ lần đếm đầu tiên
     */
    public int increment(String key, int delta, Duration window) {
        CacheEntry result = _cache.asMap().compute(key, (k, old) -> {
            Instant now = Instant.now();
            // Chưa có bộ đếm, hoặc có nhưng đã hết hạn -> bắt đầu bộ đếm mới.
            boolean fresh = old == null || now.isAfter(old.expiresAt());
            int next = Math.max(0, (fresh ? 0 : Integer.parseInt(old.payload())) + delta);
            Instant expiresAt = fresh ? now.plus(window) : old.expiresAt();   // giữ nguyên hạn cũ, không gia hạn thêm
            return new CacheEntry(String.valueOf(next), Integer.class, fresh ? now : old.createdAt(), expiresAt,
                    Math.max(1, Duration.between(now, expiresAt).toNanos()));
        });
        return Integer.parseInt(result.payload());
    }

    /** Một khoá còn sống bao lâu nữa; không có hoặc đã hết hạn -> null (25/12/2026). */
    public Duration timeLeft(String key) {
        CacheEntry entry = _cache.getIfPresent(key);
        if (entry == null || Instant.now().isAfter(entry.expiresAt())) {
            return null;
        }
        return Duration.between(Instant.now(), entry.expiresAt());
    }

    /** Xoá mọi khoá bắt đầu bằng một đoạn chữ (25/12/2026). Phải duyệt hết bộ nhớ đệm nên chỉ dùng cho việc hiếm. */
    public void deleteByPrefix(String prefix) {
        // removeIf: bỏ mọi phần tử thoả điều kiện; bỏ khoá khỏi keySet là bỏ luôn giá trị trong bộ nhớ đệm.
        _cache.asMap().keySet().removeIf(k -> k.startsWith(prefix));
    }

    public boolean delete(String key) {
        if (key == null || key.isBlank())
            return false;
        return _cache.asMap().remove(key) != null;
    }

    public void clear() {
        _cache.invalidateAll();
    }

    @SuppressWarnings("unchecked")
    public <T> T get(String key) {
        if (key == null || key.isBlank())
            return null;
        try {
            CacheEntry entry = _cache.getIfPresent(key);
            if (entry == null || entry.payload() == null) {
                return null;
            }
            if (Instant.now().isAfter(entry.expiresAt())) {
                _cache.invalidate(key);
                return null;
            }
            return (T) _objectMapper.readValue(entry.payload(), entry.valueClass());
        } catch (Exception e) {
            log.error("Failed to decode cache | Key: {}", key, e);
            return null;
        }
    }
}

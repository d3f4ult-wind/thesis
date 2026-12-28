package com.thesis.backend.service.cache;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.shared.constant.CacheKey;
import com.thesis.backend.shared.constant.ErrorMessage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * ĐỌC GHI REDIS. Redis là kho dữ liệu nằm trong bộ nhớ, rất nhanh, mỗi khoá có hạn sống rồi tự mất.
 * Dự án dùng nó cho hai việc: giữ vé đăng nhập, và đếm số lần gõ sai mật khẩu.
 * Redis hỏng thì trả lỗi 503 chứ không cho qua, vì cho qua nghĩa là ai cũng vào được.
 */
@Service
@RequiredArgsConstructor
public class CacheService {
    private final StringRedisTemplate _redisTemplate;
    private final ObjectMapper _objectMapper;

    public <T> void set(String key, T value, Duration expiration) {
        if (key == null || key.isBlank() || value == null) {
            return;
        }
        Duration ttl = expiration == null || !expiration.isPositive() ? CacheKey.DEFAULT_EXPIRATION : expiration;
        String json = _objectMapper.writeValueAsString(value);
        CacheServiceExtension.execute(() -> {
            _redisTemplate.opsForValue().set(key, json, ttl);
            return null;
        });
    }

    public <T> T get(String key, Class<T> valueClass) {
        if (key == null || key.isBlank()) {
            return null;
        }
        String json = CacheServiceExtension.execute(() -> _redisTemplate.opsForValue().get(key));
        return CacheServiceExtension.decode(_objectMapper, json, valueClass);
    }

    /** Lấy ra và xoá ngay trong một bước, nên một vé chỉ dùng được đúng một lần dù có hai yêu cầu tới cùng lúc. */
    public <T> T getAndDelete(String key, Class<T> valueClass) {
        if (key == null || key.isBlank()) {
            return null;
        }
        String json = CacheServiceExtension.execute(() -> _redisTemplate.opsForValue().getAndDelete(key));
        return CacheServiceExtension.decode(_objectMapper, json, valueClass);
    }

    /** Chỉ ghi khi khoá chưa có. Nhiều yêu cầu cùng ghi thì đúng một yêu cầu nhận về true. */
    public <T> boolean setIfAbsent(String key, T value, Duration expiration) {
        String json = _objectMapper.writeValueAsString(value);
        return Boolean.TRUE.equals(CacheServiceExtension
                .execute(() -> _redisTemplate.opsForValue().setIfAbsent(key, json, expiration)));
    }

    /** Tăng bộ đếm thêm 1 và trả về số mới. Lần tăng đầu tiên thì đặt luôn hạn sống cho bộ đếm. */
    public long increment(String key, Duration window) {
        Long value = CacheServiceExtension.execute(() -> _redisTemplate.opsForValue().increment(key));
        if (value != null && value == 1L) {
            CacheServiceExtension.execute(() -> _redisTemplate.expire(key, window));
        }
        return value == null ? 0L : value;
    }

    /** Giảm bộ đếm đi 1. Bộ đếm đã hết hạn thì thôi, không tạo ra số âm. */
    public void decrement(String key) {
        if (count(key) > 0) {
            CacheServiceExtension.execute(() -> _redisTemplate.opsForValue().decrement(key));
        }
    }

    /** Đọc bộ đếm. Chưa có thì là 0. */
    public long count(String key) {
        String value = CacheServiceExtension.execute(() -> _redisTemplate.opsForValue().get(key));
        return value == null ? 0L : Long.parseLong(value);
    }

    /** Khoá này còn sống bao lâu nữa. Không có khoá thì trả null. */
    public Duration timeLeft(String key) {
        Long millis = CacheServiceExtension
                .execute(() -> _redisTemplate.getExpire(key, TimeUnit.MILLISECONDS));
        return millis == null || millis <= 0 ? null : Duration.ofMillis(millis);
    }

    public boolean delete(String key) {
        if (key == null || key.isBlank()) {
            return false;
        }
        return Boolean.TRUE.equals(CacheServiceExtension.execute(() -> _redisTemplate.delete(key)));
    }

    /** Xoá mọi khoá bắt đầu bằng chuỗi này. */
    public void deleteByPrefix(String keyPrefix) {
        if (keyPrefix == null || keyPrefix.isBlank()) {
            return;
        }
        CacheServiceExtension.execute(() -> {
            CacheServiceExtension.deleteByJson(_redisTemplate, keyPrefix, null);
            return null;
        });
    }

    /** Xoá mọi khoá bắt đầu bằng keyPrefix mà đang giữ đúng giá trị này. Dùng để thu hết vé của một tài khoản. */
    public <T> void deleteByValue(String keyPrefix, T value) {
        if (keyPrefix == null || keyPrefix.isBlank() || value == null) {
            return;
        }
        String json = _objectMapper.writeValueAsString(value);
        CacheServiceExtension.execute(() -> {
            CacheServiceExtension.deleteByJson(_redisTemplate, keyPrefix, json);
            return null;
        });
    }

    @Slf4j
    public static class CacheServiceExtension {
        private static final int BATCH_SIZE = 500;

        private CacheServiceExtension() {
        }

        public static <T> T execute(Supplier<T> action) {
            try {
                return action.get();
            } catch (DataAccessException e) {
                log.error("Failed to access redis", e);
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, ErrorMessage.CACHE_ERROR);
            }
        }

        public static <T> T decode(ObjectMapper objectMapper, String json, Class<T> valueClass) {
            if (json == null) {
                return null;
            }
            try {
                return objectMapper.readValue(json, valueClass);
            } catch (JacksonException e) {
                log.error("Failed to decode cache | ValueType: {}", valueClass.getSimpleName());
                return null;
            }
        }

        public static void deleteByJson(StringRedisTemplate redisTemplate, String keyPrefix, String json) {
            ScanOptions options = ScanOptions.scanOptions()
                    .match(keyPrefix.replaceAll("([\\\\*?\\[\\]])", "\\\\$1") + "*")
                    .count(BATCH_SIZE)
                    .build();
            List<String> keys = new ArrayList<>();
            try (Cursor<String> cursor = redisTemplate.scan(options)) {
                cursor.forEachRemaining(keys::add);
            }
            for (int start = 0; start < keys.size(); start += BATCH_SIZE) {
                List<String> batch = keys.subList(start, Math.min(start + BATCH_SIZE, keys.size()));
                List<String> values = redisTemplate.opsForValue().multiGet(batch);
                List<String> matchedKeys = new ArrayList<>();
                for (int index = 0; index < batch.size(); index++) {
                    // json = null nghĩa là xoá hết, không cần so giá trị
                    if (json == null || json.equals(values.get(index))) {
                        matchedKeys.add(batch.get(index));
                    }
                }
                if (!matchedKeys.isEmpty()) {
                    redisTemplate.delete(matchedKeys);
                }
            }
        }
    }
}
